# SmartCampus sur Kubernetes

Utilisez un cluster de démonstration avec une classe de stockage par défaut et un contexte kubectl dédié. Terraform utilise le fournisseur Kubernetes et les mêmes manifestes que kubectl. Il ne crée aucune infrastructure cloud. Choisissez une seule méthode de gestion par installation.

## Préparation commune

Commandes Bash depuis la racine du dépôt. Vérifiez le contexte avant de créer les ressources. Pour un cluster kind local nommé kind, chargez l’image dans le cluster.

```sh
kubectl config current-context
docker build -t smartcampus:1.0 .
kind load docker-image smartcampus:1.0
kubectl create namespace smartcampus
read -rs -p "Mot de passe PostgreSQL de test : " DB_PASSWORD
kubectl -n smartcampus create secret generic smartcampus-secrets \
  --from-literal=DB_USER=smartcampus --from-literal=DB_PASSWORD="$DB_PASSWORD"
unset DB_PASSWORD
```

Le namespace et le Secret doivent exister avant le déploiement. Sur une installation existante, conservez les identifiants correspondant au volume et sautez les étapes de création déjà réalisées. Les identifiants PostgreSQL sont gérés hors de Terraform. Les comptes universitaires de démonstration restent visibles dans le script SQL du ConfigMap. Utilisez des données fictives uniquement.

## Méthode A · Terraform

Terraform 1.5+ doit pouvoir joindre le cluster lors du plan. En dehors de kind, mettez à disposition une image dans un registre accessible au cluster et définissez `TF_VAR_image` avec sa référence versionnée.

```sh
export TF_VAR_context="$(kubectl config current-context)"
terraform -chdir=terraform init
terraform -chdir=terraform fmt -check
terraform -chdir=terraform validate
terraform -chdir=terraform plan -out=campus.tfplan
terraform -chdir=terraform apply campus.tfplan
```

Le plan crée un ConfigMap SQL, deux Deployments, deux Services internes et un volume persistant de 2 Gio. Vérifiez le plan avant application. Une destruction Terraform inclut le PVC et peut supprimer les données. Sauvegardez-les avant tout retrait.

## Méthode B · kubectl

```sh
kubectl -n smartcampus create configmap smartcampus-init \
  --from-file=docker/init.sql --from-file=docker/rooms.sql \
  --dry-run=client -o yaml | kubectl apply -f -
kubectl apply -f k8s/smartcampus.yaml
```

## Vérification et mise à jour

PostgreSQL exécute les scripts montés uniquement sur un volume neuf. Si le volume contient déjà le schéma SmartCampus, appliquez la migration idempotente des salles après le démarrage de PostgreSQL.

```sh
kubectl -n smartcampus rollout status deployment/postgres
kubectl -n smartcampus exec deploy/postgres -- sh -c \
  'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -f /docker-entrypoint-initdb.d/rooms.sql'
kubectl -n smartcampus rollout status deployment/smartcampus-api
kubectl -n smartcampus get pods,svc,pvc
kubectl -n smartcampus port-forward svc/smartcampus-api 8080:80
```

Ouvrez [l’application](http://localhost:8080/) et [la sonde de disponibilité](http://localhost:8080/ready). Spring Session stocke les sessions dans PostgreSQL. Le déploiement utilise un réplica et la stratégie Recreate implique une brève interruption pendant les mises à jour.

## Déploiement depuis Jenkins

Préparez le namespace et le Secret comme indiqué plus haut. Sur l’agent Linux, installez Docker avec Compose, Terraform, Ansible et kubectl. Configurez les accès au registre pour Docker et pour le cluster. Définissez les variables suivantes dans la configuration du job.

| Variable | Exemple |
| --- | --- |
| CAMPUS_IMAGE_REPOSITORY | registry.example.org/campus/smartcampus |
| TF_VAR_context | campus-demo |
| TF_VAR_kubeconfig | /etc/jenkins/campus-kubeconfig |
| CAMPUS_TF_STATE | /var/lib/jenkins/campus-demo/terraform.tfstate |

Le répertoire parent de l’état doit être accessible en écriture et persister entre les builds sur tous les agents affectés au job. Réservez un fichier par installation. Pour reprendre une installation Terraform existante, indiquez le chemin de son état actuel.

Sélectionnez `kubernetes` pour le paramètre `DEPLOY_TARGET`. Jenkins publie l’image avec le numéro du build. Le playbook `ansible/kubernetes.yml` applique le plan Terraform et attend la disponibilité de PostgreSQL et de l’API. Le choix par défaut `compose` déploie sur l’agent.
