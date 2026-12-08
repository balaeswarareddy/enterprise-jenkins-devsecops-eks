
pipeline {

    agent {
        label 'docker'
    }

    environment {
        APP_NAME       = 'enterprise-devops-demo'
        IMAGE_NAME     = 'enterprise-devops-demo'
        IMAGE_TAG      = "${BUILD_NUMBER}"
        CONTAINER_NAME = "enterprise-smoke-${BUILD_NUMBER}"
        APP_PORT       = '18080'
    }

    options {
        timestamps()
        disableConcurrentBuilds()
        skipDefaultCheckout(true)
        timeout(time: 30, unit: 'MINUTES')
        buildDiscarder(logRotator(
            numToKeepStr: '20',
            artifactNumToKeepStr: '10'
        ))
    }

    stages {

        stage('01 - Workspace Cleanup') {
            steps {
                deleteDir()
            }
        }

        stage('02 - Checkout Source Code') {
            steps {
                git branch: 'main',
                    url: 'https://github.com/balaeswarareddy/enterprise-jenkins-devsecops-eks.git'
            }
        }

        stage('03 - Build Agent Verification') {
            steps {
                sh '''
                    echo "=== BUILD AGENT ==="
                    hostname
                    whoami

                    echo "=== JAVA ==="
                    java -version

                    echo "=== MAVEN ==="
                    mvn -version

                    echo "=== DOCKER ==="
                    docker --version

                    echo "=== TRIVY ==="
                    trivy --version

                    echo "=== GIT ==="
                    git --version
                '''
            }
        }

        stage('04 - Maven Build and Unit Tests') {
            steps {
                dir('app') {
                    sh '''
                        mvn -B clean verify
                    '''
                }
            }
            post {
                always {
                    junit(
                        testResults: 'app/target/surefire-reports/*.xml',
                        allowEmptyResults: true
                    )
                }
            }
        }

        stage('05 - SonarQube Cloud Analysis') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'sonarcloud-token',
                        variable: 'SONAR_TOKEN'
                    )
                ]) {
                    dir('app') {
                        sh '''
                            mvn -B \
                              org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                              -Dsonar.organization=balaeswarareddy \
                              -Dsonar.projectKey=balaeswarareddy_enterprise-jenkins-devsecops-eks \
                              -Dsonar.host.url=https://sonarcloud.io \
                              -Dsonar.qualitygate.wait=true
                        '''
                    }
                }
            }
        }

        stage('05 - Docker Image Build') {
            steps {
                sh '''
                    docker build \
                      -f docker/Dockerfile \
                      -t ${IMAGE_NAME}:${IMAGE_TAG} .
                '''
            }
        }

        stage('06 - Docker Image Verification') {
            steps {
                sh '''
                    docker image inspect ${IMAGE_NAME}:${IMAGE_TAG}

                    echo "=== IMAGE USER ==="

                    docker image inspect \
                      --format '{{.Config.User}}' \
                      ${IMAGE_NAME}:${IMAGE_TAG}

                    echo "=== IMAGE SIZE ==="

                    docker image ls ${IMAGE_NAME}
                '''
            }
        }

        stage('07 - Trivy Vulnerability Scan') {
            steps {
                sh '''
                    mkdir -p reports

                    trivy image \
                      --scanners vuln \
                      --format table \
                      --output reports/trivy-report.txt \
                      ${IMAGE_NAME}:${IMAGE_TAG}

                    trivy image \
                      --scanners vuln \
                      --format json \
                      --output reports/trivy-report.json \
                      ${IMAGE_NAME}:${IMAGE_TAG}

                    echo "Trivy vulnerability reports generated"
                '''
            }
        }

        stage('08 - Container Smoke Test') {
            steps {
                sh '''
                    docker rm -f ${CONTAINER_NAME} || true

                    docker run -d \
                      --name ${CONTAINER_NAME} \
                      --memory=768m \
                      --cpus=1 \
                      -p 127.0.0.1:${APP_PORT}:8080 \
                      ${IMAGE_NAME}:${IMAGE_TAG}
                '''
            }
        }

        stage('09 - Application Health Check') {
            steps {
                sh '''
                    for i in $(seq 1 30); do

                        if curl -fsS \
                          http://127.0.0.1:${APP_PORT}/actuator/health \
                          | grep -q '"status":"UP'; then

                            echo "Application Health: UP"
                            exit 0
                        fi

                        echo "Waiting for application..."
                        sleep 5
                    done

                    docker logs ${CONTAINER_NAME}
                    exit 1
                '''
            }
        }

        stage('10 - REST API Validation') {
            steps {
                sh '''
                    echo "=== HOME API ==="

                    curl -fsS \
                      http://127.0.0.1:${APP_PORT}/

                    echo

                    echo "=== STATUS API ==="

                    curl -fsS \
                      http://127.0.0.1:${APP_PORT}/api/status

                    echo
                '''
            }
        }

        stage('11 - Prometheus Metrics Validation') {
            steps {
                sh '''
                    curl -fsS \
                      http://127.0.0.1:${APP_PORT}/actuator/prometheus \
                      -o reports/prometheus-metrics.txt

                    grep -m 5 '^jvm_' \
                      reports/prometheus-metrics.txt
                '''
            }
        }

        stage('12 - Container Security Validation') {
            steps {
                sh '''
                    docker exec ${CONTAINER_NAME} id

                    CONTAINER_UID=$(docker exec \
                      ${CONTAINER_NAME} id -u)

                    if [ "$CONTAINER_UID" != "10001" ]; then
                        echo "Container is not running as expected non-root user"
                        exit 1
                    fi

                    echo "Non-root container validation successful"
                '''
            }
        }

    }

    post {

        always {

            sh '''
                docker logs ${CONTAINER_NAME} \
                  > reports/container.log 2>&1 || true

                docker rm -f ${CONTAINER_NAME} || true
            '''

            archiveArtifacts(
                artifacts: 'reports/**/*,app/target/devops-demo-1.0.0.jar',
                allowEmptyArchive: true,
                fingerprint: true
            )

            junit(
                testResults: 'app/target/surefire-reports/*.xml',
                allowEmptyResults: true
            )
        }

        success {
            echo '''
                ENTERPRISE CI PIPELINE SUCCESSFUL

                Maven Build: SUCCESS
                Docker Build: SUCCESS
                Trivy Scan: COMPLETED
                Application Health: VERIFIED
                REST API: VERIFIED
                Prometheus Metrics: VERIFIED
                Container Security: VERIFIED
            '''
        }

        failure {
            echo '''
                ENTERPRISE CI PIPELINE FAILED

                Please inspect Jenkins Console Output
                and archived reports.
            '''
        }

    }
}
