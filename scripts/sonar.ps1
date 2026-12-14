param([Parameter(Mandatory=$true)][string]$Token)
$ErrorActionPreference='Stop'
$root=(Resolve-Path "$PSScriptRoot/../backend").Path
docker run --rm --network credora_default -e "SONAR_TOKEN=$Token" -e "SONAR_HOST_URL=http://sonar:9000" -v "${root}:/app" -w /app maven:3.9-eclipse-temurin-17 mvn -B -ntp verify org.sonarsource.scanner.maven:sonar-maven-plugin:5.1.0.4751:sonar
if($LASTEXITCODE -ne 0){throw 'Analise Sonar falhou.'}
