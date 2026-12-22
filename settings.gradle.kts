pluginManagement {
    includeBuild("build-logic")
}

include("microservices:property-service")
include("spring-cloud:api-gateway")
include("api")
include("util")
include("microservices:loan-application-service")
include("microservices:assessment-service")
