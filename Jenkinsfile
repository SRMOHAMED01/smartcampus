pipeline {
    agent any
    options { disableConcurrentBuilds() }
    parameters {
        choice(name: 'DEPLOY_TARGET', choices: ['compose', 'kubernetes'], description: 'Deployment environment')
    }

    tools {
        maven 'Maven-3.9'
        jdk   'JDK17'
    }

    environment {
        IMAGE_TAG = "${env.BUILD_NUMBER}"
    }

    stages {
        stage('Checkout') {
            steps { checkout scm }
        }

        stage('Build and Test') {
            steps { sh 'mvn -B clean verify' }
            post {
                always { junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: true }
            }
        }

        stage('Build Java and React image') {
            steps {
                sh '''
                    docker compose build api frontend
                    container=$(docker create "smartcampus:$IMAGE_TAG")
                    trap 'docker rm "$container" >/dev/null' EXIT
                    docker cp "$container:/app/smartcampus.jar" target/smartcampus.jar
                '''
            }
        }

        stage('Deploy with Docker Compose') {
            when { expression { params.DEPLOY_TARGET != 'kubernetes' } }
            steps {
                sh '''
                    docker compose up -d --no-build --wait --wait-timeout 150
                    curl -fsS http://localhost:8080/ready
                    curl -fsSL http://localhost:8080/ | grep -q /assets/
                '''
            }
        }
        stage('Deploy to Kubernetes') {
            when { expression { params.DEPLOY_TARGET == 'kubernetes' } }
            steps {
                sh '''
                    set -eu
                    : "${CAMPUS_IMAGE_REPOSITORY:?Set the registry repository on the agent}"
                    export TF_VAR_image="$CAMPUS_IMAGE_REPOSITORY:$IMAGE_TAG"
                    ansible-playbook -i localhost, ansible/kubernetes.yml --syntax-check
                    docker tag "smartcampus:$IMAGE_TAG" "$TF_VAR_image"
                    docker push "$TF_VAR_image"
                    ansible-playbook -i localhost, ansible/kubernetes.yml
                '''
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'target/smartcampus.jar', fingerprint: true
            echo "SmartCampus ${IMAGE_TAG} deployed to ${params.DEPLOY_TARGET}"
        }
        failure {
            script {
                if (params.DEPLOY_TARGET != 'kubernetes') {
                    sh 'docker compose logs --tail=80 || true'
                }
            }
        }
        cleanup { cleanWs() }
    }
}
