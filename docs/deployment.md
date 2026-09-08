# Deployment — MyBlog

Quellverzeichnis: `/Users/eathanassiou/Projects/MyBlog`
Prod-Server: `root@85.215.136.154` · SSH-Key: `~/.ssh/id_rsa`

---

## Lokal (dev)

```bash
./mvnw clean package -q
cp target/MyBlog.war /usr/local/apache-tomcat-10.1.8/webapps/MyBlog.war
```

Tomcat deployed automatisch beim WAR-Drop.
URL: `http://localhost:8080/MyBlog/`

---

## Prod — `deploy-prod.sh`

```bash
./deploy-prod.sh
```

**Was das Skript macht:**
1. Baut die WAR (`./mvnw clean package`)
2. Kopiert `target/MyBlog.war` per `scp` nach `/opt/tomcat/webapps/MyBlog.war`
3. Tomcat erkennt die neue WAR und deployed automatisch — kein Neustart nötig

URL: `https://athanassiou.me/MyBlog/`
