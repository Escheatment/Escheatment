package com.escheatment.adapter;

import com.escheatment.model.UnclaimedProperty;
import com.escheatment.service.NameNormalizer;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * California State Controller's Office — Unclaimed Property
 *
 * Source: https://ucpi.sco.ca.gov/en/Property/SearchIndex
 * Data: CSV bulk downloads are available periodically.
 *
 * For MVP, this adapter can:
 *   1. Download CSV from the state portal (if URL is available)
 *   2. Parse a locally placed CSV file from ./data/raw/CA/
 *
 * CSV columns (typical):
 *   PROPERTY_ID, OWNER_NAME, OWNER_ADDRESS, OWNER_CITY,
 *   OWNER_STATE, OWNER_ZIP, PROPERTY_TYPE, CASH_REPORTED,
 *   SHARES_REPORTED, HOLDER_NAME
 */
@Component
public class CaliforniaAdapter extends BaseStateAdapter {

    // Column mapping: our field name -> CA CSV header
    private static final Map<String, String> COLUMN_MAP = Map.ofEntries(
            Map.entry("name", "OWNER_NAME"),
            Map.entry("address", "OWNER_ADDRESS"),
            Map.entry("city", "OWNER_CITY"),
            Map.entry("state", "OWNER_STATE"),
            Map.entry("zip", "OWNER_ZIP"),
            Map.entry("propertyType", "PROPERTY_TYPE"),
            Map.entry("amount", "CASH_REPORTED"),
            Map.entry("holderName", "HOLDER_NAME"),
            Map.entry("recordId", "PROPERTY_ID")
    );

    public CaliforniaAdapter(NameNormalizer normalizer) {
        super(normalizer);
    }

    @Override
    public String getStateCode() { return "CA"; }

    @Override
    public String getStateName() { return "California"; }

    @Override
    public String getClaimBaseUrl() {
        return "https://ucpi.sco.ca.gov/en/Property/SearchIndex";
    }

    @Override
    public List<UnclaimedProperty> fetchAndParse() {
        // First, check if we have a local CSV file
        Path localFile = findLocalCsv();

        if (localFile != null) {
            log.info("Using local CA data file: {}", localFile);
            return parseCsvFile(localFile, COLUMN_MAP);
        }

        // If no local file, generate sample data for MVP testing
        log.warn("No local CA data file found. Generating sample data for MVP testing.");
        log.info("To use real data, download CSV from {} and place in ./data/raw/CA/",
                getClaimBaseUrl());
        return generateSampleData();
    }

    /**
     * Look for a CSV file in the local data directory.
     */
    private Path findLocalCsv() {
        Path dataDir = Path.of("./data/raw/CA");
        if (!Files.exists(dataDir)) return null;

        try (var stream = Files.list(dataDir)) {
            return stream
                    .filter(p -> p.toString().toLowerCase().endsWith(".csv"))
                    .findFirst()
                    .orElse(null);
        } catch (Exception e) {
            log.warn("Error listing CA data dir: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Generate realistic sample data for MVP testing.
     */
    private List<UnclaimedProperty> generateSampleData() {
        List<UnclaimedProperty> records = new ArrayList<>();
        String[][] samples = {
                {"Smith, John A", "123 Main Street", "Los Angeles", "CA", "90001", "CHECKING ACCOUNT", "843.21", "Bank of America"},
                {"Johnson, Maria L", "456 Oak Avenue", "San Francisco", "CA", "94102", "INSURANCE CLAIM", "1250.00", "State Farm"},
                {"Williams, Robert", "789 Pine Blvd", "San Diego", "CA", "92101", "PAYROLL CHECK", "412.18", "Target Corporation"},
                {"Brown, Patricia K", "321 Elm Drive", "Sacramento", "CA", "95814", "UTILITY DEPOSIT", "89.50", "PG&E"},
                {"Garcia, Carlos M", "654 Cedar Lane", "San Jose", "CA", "95112", "STOCK DIVIDEND", "2100.00", "Charles Schwab"},
                {"Martinez, Ana", "987 Birch Court", "Fresno", "CA", "93721", "TAX REFUND", "324.67", "State of California"},
                {"Davis, James R", "147 Walnut Place", "Long Beach", "CA", "90802", "SAVINGS ACCOUNT", "1567.89", "Wells Fargo"},
                {"Rodriguez, Elena", "258 Maple Street", "Oakland", "CA", "94601", "LIFE INSURANCE", "5000.00", "MetLife"},
                {"Wilson, Thomas", "369 Cherry Road", "Bakersfield", "CA", "93301", "CASHIER CHECK", "275.00", "Chase Bank"},
                {"Anderson, Sarah M", "741 Spruce Ave", "Anaheim", "CA", "92801", "MUTUAL FUND", "3200.55", "Vanguard"},
                {"Taylor, Michael", "852 Ash Boulevard", "Santa Ana", "CA", "92701", "WAGES", "890.00", "Amazon"},
                {"Thomas, Jennifer", "963 Cypress Lane", "Riverside", "CA", "92501", "CERTIFICATE OF DEPOSIT", "10000.00", "Citibank"},
                {"Hernandez, Jose", "159 Redwood Drive", "Stockton", "CA", "95202", "REFUND", "156.32", "AT&T"},
                {"Moore, Elizabeth A", "267 Sequoia Court", "Irvine", "CA", "92602", "TRUST ACCOUNT", "15750.00", "Morgan Stanley"},
                {"Jackson, William", "378 Palm Street", "Chula Vista", "CA", "91910", "COURT DEPOSIT", "500.00", "San Diego Superior Court"},
                {"Lee, David K", "489 Magnolia Ave", "Fremont", "CA", "94536", "CHECKING ACCOUNT", "234.56", "US Bank"},
                {"White, Michelle", "591 Willow Road", "San Bernardino", "CA", "92401", "INSURANCE PAYMENT", "780.00", "Allstate"},
                {"Harris, Christopher", "602 Sycamore Blvd", "Modesto", "CA", "95351", "WAGES DUE", "1100.00", "Google LLC"},
                {"Clark, Amanda J", "713 Hickory Lane", "Fontana", "CA", "92335", "UTILITY REFUND", "45.78", "SoCal Edison"},
                {"Lewis, Brian", "824 Poplar Drive", "Moreno Valley", "CA", "92553", "DIVIDEND", "675.00", "Apple Inc"},
                {"Smith, Jonathan", "125 Main Street", "Los Angeles", "CA", "90001", "SAVINGS ACCOUNT", "1200.00", "Wells Fargo"},
                {"Smith, John B", "999 Sunset Blvd", "Hollywood", "CA", "90028", "INSURANCE PAYOUT", "550.00", "Prudential"},
                {"Smyth, Jon", "555 Vine Street", "Pasadena", "CA", "91101", "BANK ACCOUNT", "325.00", "TD Bank"},
        };

        for (String[] row : samples) {
            UnclaimedProperty record = new UnclaimedProperty();
            record.setSourceState("CA");
            record.setClaimUrl(getClaimBaseUrl());
            record.setFullNameRaw(row[0]);

            String[] parsed = normalizer.parseName(row[0]);
            record.setFirstName(parsed[0]);
            record.setMiddleName(parsed[1]);
            record.setLastName(parsed[2]);
            record.setSuffix(parsed[3]);

            record.setAddressLine1(normalizer.normalizeAddress(row[1]));
            record.setCity(normalizer.toTitleCase(row[2]));
            record.setState(row[3]);
            record.setZipCode(row[4]);
            record.setPropertyTypeRaw(row[5]);
            record.setPropertyType(com.escheatment.model.PropertyType.fromStateCode(row[5]));

            try {
                record.setReportedAmount(new java.math.BigDecimal(row[6]));
            } catch (Exception ignored) {}

            record.setHolderName(row[7]);
            record.setSourceRecordId("CA-SAMPLE-" + (records.size() + 1));

            record.setDedupHash(normalizer.dedupHash(
                    record.getFirstName(), record.getLastName(),
                    record.getAddressLine1(),
                    record.getPropertyType().name(),
                    record.getSourceState()));

            records.add(record);
        }

        log.info("Generated {} sample CA records", records.size());
        return records;
    }
}
