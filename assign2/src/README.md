# Instructions

## Run Ollama Docker Container:
```bash
docker run -d -v ollama:/root/.ollama -p 11434:11434 --name ollama14 ollama/ollama 
```
## Create Keystore (already done)
```bash
keytool -genkeypair -alias duke -keyalg RSA -validity 7 -keystore keystore
```

## Export the Public Certificate from the Keystore (already done)
```bash
keytool -export -alias duke -keystore keystore -rfc -file duke.cer
```

## Create Truststore for the Client (already done)
```bash
keytool -import -alias dukecert -file duke.cer -keystore truststore
```

## Compile
```bash
javac *.java
```

## Run Server
```bash
java "-Djavax.net.ssl.keyStore=keystore" "-Djavax.net.ssl.keyStorePassword=password" Server 1234
```

## Run Client
em outro terminal: 
```bash
java "-Djavax.net.ssl.trustStore=truststore" "-Djavax.net.ssl.trustStorePassword=password" Client 1234
```

## User Authentication
* User1:
    * Username: **`Cristiano`**
    * Password: **`12345`**
* User2:
    * Username: **`Zaidu`**
    * Password: **`12345`**
* User3:
    * Username: **`Eder`**
    * Password: **`2016`**
