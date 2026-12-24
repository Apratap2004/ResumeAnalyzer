FROM eclipse-temurin:21-jdk
WORKDIR /app
COPY Web.java index.html ./
RUN javac -encoding UTF-8 Web.java
CMD ["java", "-Xmx256m", "Web"]
