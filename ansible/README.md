# Configurer SmartCampus avec Ansible

Le TP7 utilise son propre état dans `infra/tp7`. Depuis la racine du dépôt, utiliser un terminal Linux ou WSL avec accès à Docker, Terraform, OpenSSH, OpenSSL et Ansible. Libérer les ports 8081, 8082, 2221 et 2222 avant l’application. Le front du TP précédent utilise également 8081.

## Préparer les accès

À la première installation, créer une clé dédiée et un coffre. Conserver le mot de passe du coffre pour les exécutions suivantes. Si le coffre existe déjà, réutiliser son mot de passe.

```bash
mkdir -p ~/.ssh
ssh-keygen -t ed25519 -f ~/.ssh/smartcampus_tp7
cp ~/.ssh/smartcampus_tp7.pub infra/tp7/noeud/cle.pub
openssl rand -hex 32 | ansible-vault encrypt_string --ask-vault-pass --stdin-name vault_app_secret > ansible/group_vars/web/vault.yml
```

Versionner le coffre chiffré et la clé publique si les mêmes accès doivent servir à reconstruire le laboratoire.

## Déployer et contrôler

```bash
terraform -chdir=infra/tp7 init
terraform -chdir=infra/tp7 validate
terraform -chdir=infra/tp7 apply
terraform -chdir=infra/tp7 output -raw inventaire > ansible/hosts.ini
cd ansible
export ANSIBLE_INVENTORY="$PWD/hosts.ini"
export ANSIBLE_PRIVATE_KEY_FILE="$HOME/.ssh/smartcampus_tp7"
export ANSIBLE_SSH_COMMON_ARGS="-o StrictHostKeyChecking=accept-new -o UserKnownHostsFile=$HOME/.ssh/smartcampus_tp7_hosts"
ansible web -m ping --ask-vault-pass
ansible-playbook site.yml --syntax-check --ask-vault-pass
ansible-playbook site.yml --ask-vault-pass
curl -i http://127.0.0.1:8081
curl -i http://127.0.0.1:8082
ansible web -b -m command -a 'stat -c "%a %U" /etc/smartcampus/app.env' --ask-vault-pass
ansible-playbook site.yml --ask-vault-pass
```

Vérifier que la page et l’en-tête X-Serveur identifient respectivement web1 et web2, que stat indique `600 root` et que la seconde exécution affiche `changed=0` pour chaque hôte. Pour retirer l’en-tête, définir `entete_serveur: false` dans `group_vars/web/vars.yml` et rejouer le playbook.

Depuis la racine, `terraform -chdir=infra/tp7 destroy` supprime le laboratoire. Après une reconstruction volontaire, retirer les anciennes entrées SSH avec `ssh-keygen -f ~/.ssh/smartcampus_tp7_hosts -R '[127.0.0.1]:2221'` puis répéter pour le port 2222.
