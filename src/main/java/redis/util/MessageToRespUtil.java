package redis.util;

public class MessageToRespUtil {

    private MessageToRespUtil() {
        //
    }

    public static String toSimpleString(String rawInput) {
        return "+" + rawInput + "\r\n";
    }

    public static String toBulkString(String rawInput) {
        if (rawInput == null) {
            return "$-1\r\n";
        }

        return String.format("$%d\r\n%s\r\n", rawInput.length(), rawInput);
    }

    public static String toSimpleError(String rawInput) {
        return "-" + rawInput + "\r\n";
    }

    public static String toArray(String rawInput) {
        String[] elements = rawInput.split(" ");
        StringBuilder respArray = new StringBuilder();

        respArray.append("*")
                .append(elements.length)
                .append("\r\n");

        for (String element: elements) {
            respArray.append(toBulkString(element));
        }

        return respArray.toString();
    }
}
