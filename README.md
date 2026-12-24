Spring AOP examples (AspectJ)
=

## Disclaimers

This project is using plain Spring Framework without Spring Boot **intentionally**.

## Technical information

| Piece of tech | Version |
|---------------|---------|
| Build Java    | 25      |
| WAR runtime   | 17      |
| Spring        | 7.0.x   |
| AspectJ       | 1.9.x   |
| Tomcat        | 11.0.x |
| Wildfly       | 41.0.x  |

Spring 7 requires a Servlet 6.1 runtime, such as Tomcat 11+ or WildFly 40+.
The WAR targets Java 17 because the `openeuler/wildfly` image runs on Java 17;
the build itself is enforced to run on Java 25.

## Deploy

Examples are tested with the minimum available Java 25 images that provide
Servlet 6.1 support: Tomcat 11.0.29 and WildFly 41.0.1.

### Automated integration tests

The integration test suite builds the WAR once, deploys it to disposable containers,
and checks all application endpoints against both runtimes. Docker or a compatible
container runtime must be available to run it:

```shell
mvn verify
```

The tested images are pinned in `pom.xml`:

* `tomcat:11.0.29-jdk25-temurin`
* `openeuler/wildfly:41.0.1-oe2403sp4`

Run only the fast build and unit-test phases with `mvn test`; the container tests
are named `*IT` and run during `mvn verify`.

### Tomcat

If you've installed Tomcat via SdkMan and observing `permission denied` error during a Tomcat launch attempt,
check the permissions on catalina.sh script.

```
-rw-r--r-- 1 starichkov starichkov  23445 May  9 14:30 catalina.sh 
```

With SdkMan you must make this script executable yourself:

```shell
chmod u+x ./catalina.sh
```

```
-rwxr--r-- 1 starichkov starichkov  23445 May  9 14:30 catalina.sh
```

## Endpoints

After deployment, under ```http://localhost:8080/spring-aop-examples``` base URL following GET-endpoints will be available:
* /afterReturning?id=100500
* /afterThrowing
* /afterThrowingNone
* /around
* /around/777
