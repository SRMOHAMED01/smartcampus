pipeline {
    agent any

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
                    docker compose build api
                    container=$(docker create "smartcampus:$IMAGE_TAG")
                    trap 'docker rm "$container" >/dev/null' EXIT
                    docker cp "$container:/app/smartcampus.jar" target/smartcampus.jar
                '''
            }
        }

        stage('Deploy with Docker Compose') {
            steps {
                sh '''
                    docker compose up -d --no-build --wait --wait-timeout 150
                    curl -fsS http://localhost:8080/ready
                    curl -fsS http://localhost:8080/ | grep -q /assets/
                '''
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'target/smartcampus.jar', fingerprint: true
            echo "SmartCampus ${IMAGE_TAG} available at http://localhost:8080/"
        }
        failure {
            sh 'docker compose logs --tail=80 || true'
        }
        cleanup { cleanWs() }
    }
}
