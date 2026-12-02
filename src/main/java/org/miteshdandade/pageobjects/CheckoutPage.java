package org.miteshdandade.pageobjects;

import org.miteshdandade.AbstractComponents.AbstractComponent;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;

import java.util.List;

public class CheckoutPage extends AbstractComponent {
    WebDriver driver;

    public CheckoutPage(WebDriver driver) {
        super(driver);
        this.driver = driver;
        PageFactory.initElements(driver, this);

    }

    @FindBy(css = ".action__submit")
    private WebElement submit;

    @FindBy(css = "[placeholder='Select Country']")
    private WebElement country;

    @FindBy(css = ".ta-results button.ta-item")
    private List<WebElement> countryOptions;

    private By results = By.cssSelector(".ta-results");

    public void selectCountry(String countryName) {
        Actions a = new Actions(driver);
        a.sendKeys(country, countryName).build().perform();
        waitForElementToAppear(results);
        WebElement matchedCountry = countryOptions.stream()
                .filter(option -> option.getText().trim().equalsIgnoreCase(countryName.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Country not found in dropdown: " + countryName));
        matchedCountry.click();
    }

    public ConfirmationPage submitOrder()
    {
        submit.click();
        return new ConfirmationPage(driver);


    }
}
