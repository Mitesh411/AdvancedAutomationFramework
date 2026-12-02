FROM maven:3.9-eclipse-temurin-21

# Install Google Chrome and minimal runtime dependencies for headless Selenium execution
RUN apt-get update && apt-get install -y --no-install-recommends \
    wget \
    gnupg \
    ca-certificates \
    && wget -q -O - https://dl.google.com/linux/linux_signing_key.pub | gpg --dearmor -o /usr/share/keyrings/google-chrome.gpg \
    && echo "deb [arch=amd64 signed-by=/usr/share/keyrings/google-chrome.gpg] http://dl.google.com/linux/chrome/deb/ stable main" > /etc/apt/sources.list.d/google-chrome.list \
    && apt-get update \
    && apt-get install -y --no-install-recommends google-chrome-stable \
    && rm -rf /var/lib/apt/lists/*

WORKDIR /app

# Cache Maven dependencies first for faster rebuilds
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy project source and test suites
COPY . .

# Run TestNG suite in headless Chrome using Selenium 4's built-in Selenium Manager
CMD ["mvn", "test", "-Dbrowser=chromeheadless"]
