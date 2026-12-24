# Runs the test suite. The API's address comes from API_BASE_URL.
FROM maven:3.9.14-eclipse-temurin-21

WORKDIR /suite

# Libraries change rarely, so they get their own cached layer.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

COPY src src

# Clear old results first, so two runs never mix in one report. Afterwards, let other users
# read the new ones, and still exit with the tests' own result.
CMD ["sh", "-c", "rm -rf target/allure-results/* && mvn -B test; result=$?; chmod -R a+rX target/allure-results; exit $result"]