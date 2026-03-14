package redis.service.message;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.util.Collections.emptyList;
import static java.util.Collections.singletonList;

public class RedisRespMessageParser {

    private static final byte SIMPLE_STRING = '+';
    private static final byte BULK_STRING = '$';
    private static final byte ARRAY = '*';

    private static final String CARRIAGE_WITH_NEWLINE = "\r\n";

    public RedisRespMessageParser() {
        // empty constructor
    }

    public List<String> parse(byte[] inputStreamBytes) {
        byte inputType = inputStreamBytes[0];
        String inputTypeAsString = new String(inputStreamBytes, StandardCharsets.UTF_8);

        return switch (inputType) {
            case SIMPLE_STRING -> parseSimpleString(inputTypeAsString);
            case BULK_STRING -> parseBulkStringContent(inputTypeAsString);
            case ARRAY -> parseArray(inputTypeAsString);
            default -> throw new IllegalStateException("Unsupported type: " + inputType);
        };
    }

    private List<String> parseSimpleString(String stringifiedInput) {
        Matcher simpleStringMatcher = RespRegexPattern.SIMPLE_STRING_PATTERN
                .pattern
                .matcher(stringifiedInput);

        if (simpleStringMatcher.find()) {
            return singletonList(simpleStringMatcher.group(1));
        }

        return emptyList();
    }

    private List<String> parseBulkStringContent(String stringifiedInput) {
        Matcher bulkStringMatcher = RespRegexPattern.BULK_STRING_PATTERN
                .pattern
                .matcher(stringifiedInput);

        List<String> bulkStrings = new ArrayList<>();

        while (bulkStringMatcher.find()) {
            bulkStrings.add(bulkStringMatcher.group(2));
        }

        return bulkStrings;
    }

    private List<String> parseArray(String stringifiedInput) {
        int arraySize = getArraySize(stringifiedInput);

        String stringifiedArrayByte = new String(new byte[]{ARRAY}, StandardCharsets.UTF_8);
        String removablePart = stringifiedArrayByte + arraySize + CARRIAGE_WITH_NEWLINE;
        String cleanArrayContent = stringifiedInput.replace(removablePart, "");

        List<String> result = parseBulkStringContent(cleanArrayContent);

        if (result.size() != arraySize) {
            throw new IllegalStateException("Array size from raw input does not match with parsed results");
        }

        return result;
    }

    private int getArraySize(String stringifiedInput) {
        Matcher arraySizeMatcher = RespRegexPattern.ARRAY_PATTERN
                .pattern
                .matcher(stringifiedInput);

        if (arraySizeMatcher.find()) {
            return Integer.parseInt(arraySizeMatcher.group(1));
        }

        return -1;
    }

    public enum RespRegexPattern {
        SIMPLE_STRING_PATTERN(Pattern.compile("\\+([^\\r\\n]+)\\r\\n")),
        BULK_STRING_PATTERN(Pattern.compile("\\$(-?\\d+)\r\n(.*?)\r\n", Pattern.DOTALL)),
        ARRAY_PATTERN(Pattern.compile("\\*(\\d+)\\r\\n"));

        private final Pattern pattern;

        RespRegexPattern(Pattern pattern) {
            this.pattern = pattern;
        }
    }
}
