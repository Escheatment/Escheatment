package com.escheatment.adapter;

import com.escheatment.model.UnclaimedProperty;
import com.escheatment.service.NameNormalizer;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Texas Comptroller — Unclaimed Property
 *
 * Source: https://claimittexas.org
 * Data portal: https://comptroller.texas.gov/programs/unclaimed-property/
 *
 * TX CSV typical columns:
 *   OWNER_NAME, OWNER_STREET, OWNER_CITY, OWNER_STATE, OWNER_ZIP,
 *   PROPERTY_TYPE, REPORTED_VALUE, HOLDER_NAME, REPORT_YEAR
 */
@Component
public class TexasAdapter extends BaseStateAdapter {

    private static final Map<String, String> COLUMN_MAP = Map.ofEntries(
            Map.entry("name", "OWNER_NAME"),
            Map.entry("address", "OWNER_STREET"),
            Map.entry("city", "OWNER_CITY"),
            Map.entry("state", "OWNER_STATE"),
            Map.entry("zip", "OWNER_ZIP"),
            Map.entry("propertyType", "PROPERTY_TYPE"),
            Map.entry("amount", "REPORTED_VALUE"),
            Map.entry("holderName", "HOLDER_NAME"),
            Map.entry("recordId", "PROPERTY_ID")
    );

    public TexasAdapter(NameNormalizer normalizer) {
        super(normalizer);
    }

    @Override
    public String getStateCode() { return "TX"; }

    @Override
    public String getStateName() { return "Texas"; }

    @Override
    public String getClaimBaseUrl() {
        return "https://claimittexas.org";
    }

    @Override
    public List<UnclaimedProperty> fetchAndParse() {
        Path localFile = findLocalCsv();

        if (localFile != null) {
            log.info("Using local TX data file: {}", localFile);
            return parseCsvFile(localFile, COLUMN_MAP);
        }

        log.warn("No local TX data file found. Generating sample data for MVP testing.");
        log.info("To use real data, place CSV in ./data/raw/TX/");
        return generateSampleData();
    }

    private Path findLocalCsv() {
        Path dataDir = Path.of("./data/raw/TX");
        if (!Files.exists(dataDir)) return null;
        try (var stream = Files.list(dataDir)) {
            return stream.filter(p -> p.toString().toLowerCase().endsWith(".csv"))
                    .findFirst().orElse(null);
        } catch (Exception e) { return null; }
    }

    private List<UnclaimedProperty> generateSampleData() {
        List<UnclaimedProperty> records = new ArrayList<>();
        String[][] samples = {
                {"Johnson, William R", "100 Congress Ave", "Austin", "TX", "78701", "CHECKING ACCOUNT", "562.30", "Chase Bank"},
                {"Smith, Mary Ann", "200 Main Street", "Houston", "TX", "77001", "PAYROLL", "1845.00", "ExxonMobil"},
                {"Williams, David", "300 Commerce St", "Dallas", "TX", "75201", "INSURANCE PROCEEDS", "3200.00", "Allstate Insurance"},
                {"Garcia, Rosa M", "400 River Walk", "San Antonio", "TX", "78205", "SAVINGS ACCOUNT", "723.45", "Frost Bank"},
                {"Martinez, Luis", "500 Beach Blvd", "Corpus Christi", "TX", "78401", "UTILITY DEPOSIT", "125.00", "AEP Texas"},
                {"Davis, Rebecca", "600 University Dr", "College Station", "TX", "77840", "REFUND", "89.99", "Texas A&M University"},
                {"Brown, James K", "700 Lamar St", "Fort Worth", "TX", "76102", "DIVIDEND", "1500.00", "AT&T Inc"},
                {"Jones, Patricia", "800 Preston Rd", "Plano", "TX", "75024", "LIFE INSURANCE", "25000.00", "MetLife"},
                {"Wilson, Michael T", "900 Memorial Dr", "Houston", "TX", "77024", "MINERAL ROYALTY", "4567.89", "Apache Corporation"},
                {"Anderson, Linda", "1000 Mesa St", "El Paso", "TX", "79901", "WAGES", "678.50", "Walmart"},
                {"Taylor, Robert", "150 Travis St", "Houston", "TX", "77002", "COURT DEPOSIT", "2000.00", "Harris County Court"},
                {"Thomas, Sarah", "250 Pecan St", "Austin", "TX", "78702", "TRUST FUND", "8500.00", "Fidelity"},
                {"Moore, Christopher", "350 Elm St", "Dallas", "TX", "75202", "STOCK", "945.00", "TD Ameritrade"},
                {"Jackson, Angela M", "450 Oak Lawn Ave", "Dallas", "TX", "75219", "CERTIFICATE OF DEPOSIT", "5000.00", "Capital One"},
                {"White, Daniel", "550 Kirby Dr", "Houston", "TX", "77098", "CASHIER CHECK", "1200.00", "Wells Fargo"},
                {"Smith, John", "123 Lone Star Lane", "Austin", "TX", "78703", "BANK ACCOUNT", "999.00", "BBVA"},
                {"Smythe, Jon A", "456 Alamo Plaza", "San Antonio", "TX", "78206", "CHECKING ACCOUNT", "412.00", "USAA"},
        };

        for (String[] row : samples) {
            UnclaimedProperty record = new UnclaimedProperty();
            record.setSourceState("TX");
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
            record.setSourceRecordId("TX-SAMPLE-" + (records.size() + 1));
            record.setDedupHash(normalizer.dedupHash(
                    record.getFirstName(), record.getLastName(),
                    record.getAddressLine1(), record.getPropertyType().name(), record.getSourceState()));
            records.add(record);
        }
        log.info("Generated {} sample TX records", records.size());
        return records;
    }
}
