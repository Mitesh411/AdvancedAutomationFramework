package org.miteshdandade.pageobjects;

/**
 * Thrown when a requested product cannot be located in the product catalogue.
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(String productName) {
        super("Product not found in catalogue: " + productName);
    }
}
