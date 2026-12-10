
package com.voapi2.testing;

public class PayloadGenerator {

    public String generatePayload(String vulnerabilityType) {

        if (vulnerabilityType == null) {
            return "TEST_PAYLOAD";
        }

        switch (vulnerabilityType.trim().toUpperCase()) {

            case "BOLA":
                return "BOLA_TEST_RESOURCE_ID";

            case "AUTHENTICATION":
                return "INVALID_TEST_TOKEN";

            case "INPUT_VALIDATION":
                // Intentionally exceeds the validation endpoint's
                // maximum length of 20 characters.
                return "{\"testInput\":\"INVALID_INPUT_VALUE_EXCEEDS_LIMIT\"}";

            case "AUTHORIZATION":
                return "AUTHORIZATION_TEST";

            default:
                return "TEST_PAYLOAD";
        }
    }
}
