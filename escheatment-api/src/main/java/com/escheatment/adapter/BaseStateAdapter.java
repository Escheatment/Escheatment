package com.escheatment.adapter;

import com.escheatment.model.PropertyType;
import com.escheatment.model.UnclaimedProperty;
import com.escheatment.service.NameNormalizer;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Base class with shared logic for state adapters.
 * Handles CSV downloading, parsing, and field mapping.
 */
public abstract class BaseStateAdapter implements StateAdapter {

    protected final Logger log = LoggerFactory.getLogger(getClass());
    protected final NameNormalizer normalizer;
    protected final HttpClient httpClient;

    public BaseStateAdapter(NameNormalizer normalizer) {
        this.normalizer = normalizer;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(30))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    /**
     * Download a file from URL and save locally. Returns the local path.
     */
    protected Path downloadFile(String url, String filename) throws Exception {
        Path dataDir = Paths.get("./data/raw/" + getStateCode());
        Files.createDirectories(dataDir);
        Path target = dataDir.resolve(filename);

        log.info("Downloading {} to {}", url, target);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .header("User-Agent", "EscheatmentPlatform/1.0 (data-research)")
                .GET()
                .build();

        HttpResponse<Path> response = httpClient.send(request,
                HttpResponse.BodyHandlers.ofFile(target));

        if (response.statusCode() != 200) {
            throw new IOException("HTTP " + response.statusCode() + " downloading " + url);
        }

        log.info("Downloaded {} ({} bytes)", filename, Files.size(target));
        return target;
    }

    /**
     * Parse a CSV file into UnclaimedProperty records.
     * Subclasses provide the column mapping.
     */
    protected List<UnclaimedProperty> parseCsvFile(Path csvPath, Map<String, String> columnMapping) {
        List<UnclaimedProperty> records = new ArrayList<>();

        try (CSVReader reader = new CSVReaderBuilder(
                new InputStreamReader(Files.newInputStream(csvPath)))
                .withSkipLines(0) // Don't skip — we'll use the header
                .build()) {

            String[] headers = reader.readNext();
            if (headers == null) {
                log.warn("Empty CSV file: {}", csvPath);
                return records;
            }

            // Build header index: normalized_header -> column_index
            Map<String, Integer> headerIndex = new java.util.HashMap<>();
            for (int i = 0; i < headers.length; i++) {
                headerIndex.put(headers[i].trim().toUpperCase(), i);
            }

            String[] row;
            int lineNum = 1;
            while ((row = reader.readNext()) != null) {
                lineNum++;
                try {
                    UnclaimedProperty record = mapRow(row, headerIndex, columnMapping);
                    if (record != null) {
                        records.add(record);
                    }
                } catch (Exception e) {
                    if (lineNum % 10000 == 0) {
                        log.warn("Error at line {}: {}", lineNum, e.getMessage());
                    }
                }

                if (lineNum % 100000 == 0) {
                    log.info("Parsed {} lines from {}", lineNum, csvPath.getFileName());
                }
            }

            log.info("Parsed {} records from {}", records.size(), csvPath.getFileName());

        } catch (Exception e) {
            log.error("Error parsing CSV {}: {}", csvPath, e.getMessage(), e);
        }

        return records;
    }

    /**
     * Map a CSV row to an UnclaimedProperty record using column mapping.
     *
     * columnMapping maps our field names to the state's CSV header names:
     *   "name" -> "OWNER_NAME"
     *   "firstName" -> "FIRST_NAME"  (if available)
     *   "lastName" -> "LAST_NAME"    (if available)
     *   "address" -> "OWNER_ADDRESS"
     *   "city" -> "OWNER_CITY"
     *   "state" -> "OWNER_STATE"
     *   "zip" -> "OWNER_ZIP"
     *   "amount" -> "CASH_REPORTED"
     *   "propertyType" -> "PROPERTY_TYPE"
     *   "holderName" -> "HOLDER_NAME"
     *   "recordId" -> "PROPERTY_ID"
     */
    protected UnclaimedProperty mapRow(String[] row, Map<String, Integer> headerIndex,
                                        Map<String, String> columnMapping) {
        UnclaimedProperty record = new UnclaimedProperty();
        record.setSourceState(getStateCode());
        record.setClaimUrl(getClaimBaseUrl());

        // Name handling
        String fullName = getField(row, headerIndex, columnMapping, "name");
        String firstName = getField(row, headerIndex, columnMapping, "firstName");
        String lastName = getField(row, headerIndex, columnMapping, "lastName");

        if (fullName != null && !fullName.isBlank()) {
            record.setFullNameRaw(fullName.trim());
            String[] parsed = normalizer.parseName(fullName);
            record.setFirstName(parsed[0]);
            record.setMiddleName(parsed[1]);
            record.setLastName(parsed[2]);
            record.setSuffix(parsed[3]);
        } else if (lastName != null && !lastName.isBlank()) {
            record.setLastName(normalizer.toTitleCase(lastName));
            record.setFirstName(firstName != null ? normalizer.toTitleCase(firstName) : "");
            record.setFullNameRaw(
                    (firstName != null ? firstName + " " : "") + lastName);
        }

        // Skip records without a name
        if (record.getLastName() == null || record.getLastName().isBlank()) {
            return null;
        }

        // Address
        String address = getField(row, headerIndex, columnMapping, "address");
        record.setAddressLine1(address != null ? normalizer.normalizeAddress(address) : "");

        String city = getField(row, headerIndex, columnMapping, "city");
        record.setCity(city != null ? normalizer.toTitleCase(city) : "");

        String state = getField(row, headerIndex, columnMapping, "state");
        record.setState(state != null ? state.trim().toUpperCase() : getStateCode());

        String zip = getField(row, headerIndex, columnMapping, "zip");
        record.setZipCode(normalizer.normalizeZip(zip));

        // Property info
        String propType = getField(row, headerIndex, columnMapping, "propertyType");
        record.setPropertyTypeRaw(propType);
        record.setPropertyType(PropertyType.fromStateCode(propType));

        String amount = getField(row, headerIndex, columnMapping, "amount");
        if (amount != null && !amount.isBlank()) {
            try {
                String cleaned = amount.replaceAll("[^0-9.]", "");
                if (!cleaned.isEmpty()) {
                    record.setReportedAmount(new BigDecimal(cleaned));
                }
            } catch (NumberFormatException ignored) {}
        }

        String holder = getField(row, headerIndex, columnMapping, "holderName");
        record.setHolderName(holder != null ? holder.trim() : "");

        String recordId = getField(row, headerIndex, columnMapping, "recordId");
        record.setSourceRecordId(recordId != null ? recordId.trim() : "");

        // Generate dedup hash
        record.setDedupHash(normalizer.dedupHash(
                record.getFirstName(), record.getLastName(),
                record.getAddressLine1(),
                record.getPropertyType() != null ? record.getPropertyType().name() : "",
                record.getSourceState()
        ));

        return record;
    }

    /**
     * Get a field value from a CSV row using column mapping.
     */
    protected String getField(String[] row, Map<String, Integer> headerIndex,
                              Map<String, String> columnMapping, String ourField) {
        String theirColumn = columnMapping.get(ourField);
        if (theirColumn == null) return null;

        Integer idx = headerIndex.get(theirColumn.toUpperCase());
        if (idx == null || idx >= row.length) return null;

        String val = row[idx].trim();
        return val.isEmpty() ? null : val;
    }

    /**
     * Load a CSV from the local data directory (for re-processing).
     */
    protected Path getLocalDataPath(String filename) {
        return Paths.get("./data/raw/" + getStateCode() + "/" + filename);
    }
}
