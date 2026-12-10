
package com.voapi2.security;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

@Component
public class ExternalTargetUrlValidator {

    public void validate(String baseUrl) {

        try {
            URI uri = new URI(baseUrl.trim());

            if (!"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException(
                        "External API must use HTTPS");
            }

            if (uri.getHost() == null
                    || uri.getHost().isBlank()
                    || uri.getUserInfo() != null
                    || uri.getQuery() != null
                    || uri.getFragment() != null) {
                throw new IllegalArgumentException(
                        "Invalid external API base URL");
            }

            if (uri.getPort() == 0 || uri.getPort() > 65535) {
                throw new IllegalArgumentException(
                        "Invalid external API port");
            }

            InetAddress[] addresses =
                    InetAddress.getAllByName(uri.getHost());

            if (addresses.length == 0) {
                throw new IllegalArgumentException(
                        "External API host could not be resolved");
            }

            for (InetAddress address : addresses) {
                if (!isPublicAddress(address)) {
                    throw new IllegalArgumentException(
                            "External API URL resolves to a private or reserved IP address");
                }
            }

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalArgumentException(
                    "Unable to validate external API URL");
        }
    }

    private boolean isPublicAddress(InetAddress address) {

        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return false;
        }

        byte[] bytes = address.getAddress();

        if (bytes.length == 4) {
            int a = bytes[0] & 0xFF;
            int b = bytes[1] & 0xFF;

            if (a == 0 || a == 10 || a == 127
                    || a >= 224) {
                return false;
            }

            if (a == 100 && b >= 64 && b <= 127) {
                return false;
            }

            if (a == 169 && b == 254) {
                return false;
            }

            if (a == 172 && b >= 16 && b <= 31) {
                return false;
            }

            if (a == 192 && (b == 0 || b == 168)) {
                return false;
            }

            if (a == 192 && b == 0
                    && (bytes[2] & 0xFF) == 2) {
                return false;
            }

            if (a == 198 && (b == 18 || b == 19)) {
                return false;
            }

            if (a == 198 && b == 51
                    && (bytes[2] & 0xFF) == 100) {
                return false;
            }

            if (a == 203 && b == 0
                    && (bytes[2] & 0xFF) == 113) {
                return false;
            }

            return true;
        }

        // Allow only globally routable IPv6 unicast addresses.
        if (bytes.length == 16) {

            if ((bytes[0] & 0xE0) != 0x20) {
                return false;
            }

            // Reject documentation and transition ranges.
            if ((bytes[0] & 0xFF) == 0x20
                    && (bytes[1] & 0xFF) == 0x01
                    && ((bytes[2] & 0xFF) == 0x0D
                    || (bytes[2] & 0xFF) == 0x00)) {
                return false;
            }

            // Reject 6to4 addresses.
            if ((bytes[0] & 0xFF) == 0x20
                    && (bytes[1] & 0xFF) == 0x02) {
                return false;
            }

            return true;
        }

        return false;
    }
}
