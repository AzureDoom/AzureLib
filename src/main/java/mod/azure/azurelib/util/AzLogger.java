package mod.azure.azurelib.util;

import cpw.mods.fml.common.FMLLog;

import java.util.logging.Level;
import java.util.logging.Logger;

public final class AzLogger {

    private final Logger delegate;

    private AzLogger(Logger delegate) {
        this.delegate = delegate;
    }

    public static AzLogger getLogger(String name) {
        Logger logger = Logger.getLogger(name);
        logger.setParent(FMLLog.getLogger());
        return new AzLogger(logger);
    }

    public static AzLogger getLogger(Class<?> type) {
        return getLogger(type.getName());
    }

    public void debug(String message, Object... args) {
        log(Level.FINE, message, args);
    }

    public void info(String message, Object... args) {
        log(Level.INFO, message, args);
    }

    public void warn(String message, Object... args) {
        log(Level.WARNING, message, args);
    }

    public void error(String message, Object... args) {
        log(Level.SEVERE, message, args);
    }

    private void log(Level level, String message, Object[] args) {
        if (!delegate.isLoggable(level)) {
            return;
        }

        StringBuilder text = new StringBuilder(message.length() + 32);
        int used = 0;
        int from = 0;
        int marker;

        while (used < args.length && (marker = message.indexOf("{}", from)) >= 0) {
            text.append(message, from, marker).append(args[used++]);
            from = marker + 2;
        }

        text.append(message, from, message.length());

        Throwable thrown = used < args.length && args[args.length - 1] instanceof Throwable
            ? (Throwable) args[args.length - 1]
            : null;

        delegate.log(level, text.toString(), thrown);
    }
}
