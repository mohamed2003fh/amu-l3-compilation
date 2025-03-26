package util;

public class ErrorHandler {
    public static void erreur(Error errorType, String message) {
        String fullMessage = "Error [" + errorType.code() + "] " + errorType + ": " + message;
        throw new RuntimeException(fullMessage); // Or use System.err.println(fullMessage) and exit
    }

    public static void erreur(Error errorType) {
        erreur(errorType, errorType.message());
    }
}