package com.escheatment.adapter;

import com.escheatment.model.UnclaimedProperty;
import com.escheatment.service.NameNormalizer;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Illinois Treasurer — I-Cash Unclaimed Property
 *
 * Source: https://icash.illinoistreasurer.gov
 *
 * IL CSV typical columns:
 *   REPORTED_OWNER_NAME, REPORTED_OWNER_ADDRESS, REPORTED_OWNER_CITY,
 *   REPORTED_OWNER_STATE, REPORTED_OWNER_ZIP, PROPERTY_TYPE_DESC,
 *   REPORTED_CASH_VALUE, HOLDER_NAME
 */
@Component
public class IllinoisAdapter extends BaseStateAdapter {

    private static final Map<String, String> COLUMN_MAP = Map.ofEntries(
            Map.entry("name", "REPORTED_OWNER_NAME"),
            Map.entry("address", "REPORTED_OWNER_ADDRESS"),
            Map.entry("city", "REPORTED_OWNER_CITY"),
            Map.entry("state", "REPORTED_OWNER_STATE"),
            Map.entry("zip", "REPORTED_OWNER_ZIP"),
            Map.entry("propertyType", "PROPERTY_TYPE_DESC"),
            Map.entry("amount", "REPORTED_CASH_VALUE"),
            Map.entry("holderName", "HOLDER_NAME"),
            Map.entry("recordId", "PROPERTY_ID")
    );

    public IllinoisAdapter(NameNormalizer normalizer) {
        super(normalizer);
    }

    @Override
    public String getStateCode() { return "IL"; }

    @Override
    public String getStateName() { return "Illinois"; }

    @Override
    public String getClaimBaseUrl() {
        return "https://icash.illinoistreasurer.gov";
    }

    @Override
    public List<UnclaimedProperty> fetchAndParse() {
        Path localFile = findLocalCsv();

        if (localFile != null) {
            log.info("Using local IL data file: {}", localFile);
            return parseCsvFile(localFile, COLUMN_MAP);
        }

        log.warn("No local IL data file found. Generating sample data for MVP testing.");
        log.info("To use real data, place CSV in ./data/raw/IL/");
        return generateSampleData();
    }

    private Path findLocalCsv() {
        Path dataDir = Path.of("./data/raw/IL");
        if (!Files.exists(dataDir)) return null;
        try (var stream = Files.list(dataDir)) {
            return stream.filter(p -> p.toString().toLowerCase().endsWith(".csv"))
                    .findFirst().orElse(null);
        } catch (Exception e) { return null; }
    }

    private List<UnclaimedProperty> generateSampleData() {
        List<UnclaimedProperty> records = new ArrayList<>();
        String[][] samples = {
                {"Miller, Kenneth J", "100 Michigan Ave", "Chicago", "IL", "60601", "BANK ACCOUNT", "445.67", "BMO Harris Bank"},
                {"Davis, Sandra", "200 State Street", "Springfield", "IL", "62701", "INSURANCE CLAIM", "2300.00", "State Farm Insurance"},
                {"Wilson, Kevin", "300 Lincoln Way", "Peoria", "IL", "61602", "PAYROLL CHECK", "567.89", "Caterpillar Inc"},
                {"Moore, Karen L", "400 Sheridan Rd", "Evanston", "IL", "60201", "UTILITY DEPOSIT", "95.00", "ComEd"},
                {"Taylor, Anthony", "500 Grand Ave", "Waukegan", "IL", "60085", "DIVIDEND", "1750.00", "Abbott Laboratories"},
                {"Anderson, Lisa", "600 Broadway St", "Quincy", "IL", "62301", "TAX REFUND", "234.00", "State of Illinois"},
                {"Thomas, Richard", "700 College Ave", "Champaign", "IL", "61820", "SAVINGS ACCOUNT", "890.12", "First Midwest Bank"},
                {"Jackson, Michelle R", "800 Adams St", "Chicago", "IL", "60607", "LIFE INSURANCE", "15000.00", "Northwestern Mutual"},
                {"Harris, Steven", "900 Oak Park Ave", "Oak Park", "IL", "60302", "COURT DEPOSIT", "1500.00", "Cook County Court"},
                {"Martin, Nancy", "1000 Galena Blvd", "Aurora", "IL", "60506", "REFUND", "67.50", "Nicor Gas"},
                {"Clark, Joseph M", "150 Wacker Dr", "Chicago", "IL", "60606", "STOCK", "3400.00", "Northern Trust"},
                {"Lewis, Dorothy", "250 Green Bay Rd", "Wilmette", "IL", "60091", "TRUST ACCOUNT", "22000.00", "JP Morgan"},
                {"Robinson, Charles", "350 Main St", "Rockford", "IL", "61101", "WAGES DUE", "445.00", "Deere & Company"},
                {"Walker, Betty", "450 Jefferson St", "Joliet", "IL", "60432", "CERTIFICATE OF DEPOSIT", "8000.00", "Wintrust Bank"},
                {"Smith, John", "555 Lake Shore Dr", "Chicago", "IL", "60611", "CHECKING ACCOUNT", "712.34", "Chase Bank"},
                {"Smyth, Jonathan", "777 Dearborn St", "Chicago", "IL", "60605", "BANK ACCOUNT", "289.00", "Byline Bank"},
        };

        for (String[] row : samples) {
            UnclaimedProperty record = new UnclaimedProperty();
            record.setSourceState("IL");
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
            try { record.setReportedAmount(new java.math.BigDecimal(row[6])); } catch (Exception ignored) {}
            record.setHolderName(row[7]);
            record.setSourceRecordId("IL-SAMPLE-" + (records.size() + 1));
            record.setDedupHash(normalizer.dedupHash(
                    record.getFirstName(), record.getLastName(),
                    record.getAddressLine1(), record.getPropertyType().name(), record.getSourceState()));
            records.add(record);
        }
        log.info("Generated {} sample IL records", records.size());
        return records;
    }
}
