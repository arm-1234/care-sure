# CareSure Protos
Protocol Buffer definitions for the CareSure Health Insurance Platform.

## Services
- **PolicyService** - Policy lifecycle management (create, update, cancel)
- **ClaimService** - Claim submission and adjudication
- **ProviderService** - Healthcare provider registry

## Build
```bash
mvn clean compile
```
## Install to Local Maven Repository
```bash
mvn clean install
```
Then use in your Spring Boot project:
```xml
<dependency>
    <groupId>com.caresure</groupId>
    <artifactId>caresure-protos</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```
