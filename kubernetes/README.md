# UniFlow sur Minikube

Commandes PowerShell depuis la racine, avec Minikube, kubectl et un pilote disponible. Utiliser un profil de démonstration distinct pour isoler les données des ateliers. Vérifier le contexte avant toute modification. Le service PostgreSQL est désormais headless. Sur un ancien cluster, le champ `clusterIP` de `db` est immuable. Le nouveau profil évite de modifier ce service en place.

## Préparer le cluster

```powershell
minikube start -p uniflow --cpus=2 --memory=4096
kubectl config use-context uniflow
kubectl config current-context
kubectl apply -f kubernetes/namespace.yaml
minikube -p uniflow image build -t uniflow:local-v1 .
```

### Créer le Secret une seule fois

`secret.yaml.example` décrit les clés attendues et reste exclu de `kubectl apply -f kubernetes/`. Le bloc suivant crée un mot de passe aléatoire en mémoire et transmet le manifeste sur l'entrée standard. Ne pas le rejouer pour changer les accès d'une base déjà initialisée. Préserver le Secret avec son PVC. Changer un Secret seul ne modifie pas le rôle PostgreSQL. Un Secret ne garantit pas le chiffrement au repos.

```powershell
$octets = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($octets)
$rng.Dispose()
@{
  apiVersion = 'v1'
  kind = 'Secret'
  metadata = @{ name = 'db-credentials'; namespace = 'etudiants' }
  type = 'Opaque'
  stringData = @{
    POSTGRES_DB = 'universite'
    POSTGRES_USER = 'appuser'
    POSTGRES_PASSWORD = [Convert]::ToBase64String($octets)
  }
} | ConvertTo-Json -Depth 4 | kubectl create -f -
Remove-Variable octets
```

## Déployer et observer

```powershell
kubectl apply -f kubernetes/
kubectl -n etudiants rollout status statefulset/db --timeout=300s
kubectl -n etudiants rollout status deployment/web --timeout=300s
kubectl -n etudiants get pods,svc,deploy,sts,pvc
kubectl -n etudiants logs deployment/web --tail=80
kubectl -n etudiants port-forward svc/web 8080:8080
```

Laisser le transfert actif. Dans un second terminal, exécuter le [scénario API](../README.md#api-et-vérification) et conserver `$i.id`. En cas de remplacement du Pod web sélectionné, relancer le transfert.

Le ConfigMap fournit l'URL JDBC. Les deux charges utilisent le même Secret. Garder le nom de base synchronisé avec l'URL. PostgreSQL utilise un seul Pod et un PVC de 1 Gi. L'application démarre avec un seul réplica pour initialiser le schéma. Ses sondes de démarrage et de vivacité interrogent `liveness`. La sonde de disponibilité interroge `readiness` avec la base.

### Vérifier la persistance

Sur ce cluster de test uniquement, provoquer une brève interruption de la base. Vérifier le nom et l'UID du PVC avant et après, puis comparer les données du même enregistrement.

```powershell
kubectl -n etudiants get pvc donnees-db-0 -o custom-columns=NAME:.metadata.name,UID:.metadata.uid
kubectl -n etudiants delete pod db-0
kubectl -n etudiants rollout status statefulset/db --timeout=300s
kubectl -n etudiants wait --for=condition=Ready pod/db-0 --timeout=180s
kubectl -n etudiants wait --for=condition=Ready pod -l app=web --timeout=180s
kubectl -n etudiants get pvc donnees-db-0 -o custom-columns=NAME:.metadata.name,UID:.metadata.uid
Invoke-RestMethod "$base/api/inscriptions/$($i.id)"
```

### Augmenter le nombre de réplicas et mettre à jour l'image

Après initialisation, passer en validation du schéma. Garder PostgreSQL à un seul réplica. Préparer une seconde révision compatible du code avant de construire `local-v2`. La stratégie du Deployment conserve les Pods disponibles et ajoute au maximum un Pod pendant le remplacement.

```powershell
kubectl -n etudiants set env deployment/web DDL_AUTO=validate
kubectl -n etudiants rollout status deployment/web --timeout=300s
kubectl -n etudiants scale deployment/web --replicas=3
kubectl -n etudiants rollout status deployment/web --timeout=300s
kubectl -n etudiants get pods -l app=web -o wide
kubectl -n etudiants get endpointslices -l kubernetes.io/service-name=web
minikube -p uniflow image build -t uniflow:local-v2 .
kubectl -n etudiants set image deployment/web web=uniflow:local-v2
kubectl -n etudiants rollout status deployment/web --timeout=300s
kubectl -n etudiants rollout history deployment/web
kubectl -n etudiants get pods -l app=web -o custom-columns=NAME:.metadata.name,IMAGE:.spec.containers[0].image
```

Relancer le port-forward et vérifier la lecture de l'inscription. En cas de régression compatible avec le schéma, utiliser `kubectl -n etudiants rollout undo deployment/web`. Un nouvel `apply` du Deployment initial peut rétablir son image et son nombre de réplicas.

## Diagnostic

```powershell
kubectl -n etudiants get events --sort-by=.metadata.creationTimestamp
kubectl -n etudiants describe pods -l app=web
kubectl -n etudiants logs -l app=web --prefix --tail=80
kubectl -n etudiants logs db-0 --tail=80
kubectl -n etudiants describe pvc donnees-db-0
minikube -p uniflow image ls
```

Pour `ImagePullBackOff`, comparer le tag au contenu du profil Minikube. Pour `CreateContainerConfigError`, vérifier les noms des références sans afficher les valeurs du Secret. Pour un Pod en redémarrage, consulter `kubectl -n etudiants logs deployment/web --previous`. Si le PVC reste `Pending`, vérifier `kubectl get storageclass` et les événements du PVC. Arrêter le profil avec `minikube stop -p uniflow`.
