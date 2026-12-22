FROM ubuntu:24.04
RUN apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y --no-install-recommends openssh-server python3 python3-apt sudo && rm -rf /var/lib/apt/lists/* /etc/ssh/ssh_host_* && useradd -m -s /bin/bash deploy && install -d -m 0700 -o deploy -g deploy /home/deploy/.ssh && echo 'deploy ALL=(ALL) NOPASSWD: ALL' > /etc/sudoers.d/deploy && chmod 0440 /etc/sudoers.d/deploy
COPY --chown=deploy:deploy --chmod=0600 cle.pub /home/deploy/.ssh/authorized_keys
CMD ["sh", "-ec", "mkdir -p /run/sshd && ssh-keygen -A && exec /usr/sbin/sshd -D -e -o PasswordAuthentication=no -o PermitRootLogin=no"]
