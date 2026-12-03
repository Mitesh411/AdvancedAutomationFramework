package org.miteshdandade.TestComponents;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.miteshdandade.resources.ConfigReader;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public class Retry implements IRetryAnalyzer {

    private static final Logger logger = LogManager.getLogger(Retry.class);
    private int count = 0;

    @Override
    public boolean retry(ITestResult result) {
        int maxTry = ConfigReader.getInt("maxRetryCount", 1);
        if (count < maxTry) {
            count++;
            FlakinessTracker.getInstance().recordRetry(result);
            logger.warn("Retrying test {} (attempt {}/{})",
                    FlakinessTracker.getTestId(result), count, maxTry);
            return true;
        }
        return false;
    }
}
