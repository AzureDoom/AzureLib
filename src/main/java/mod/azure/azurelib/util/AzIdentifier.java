package mod.azure.azurelib.util;

import java.util.Locale;

public final class AzIdentifier {

    private final String namespace;

    private final String path;

    public AzIdentifier(String namespace, String path) {
        this.namespace = namespace.toLowerCase(Locale.ROOT);
        this.path = path;
    }

    public String getNamespace() {
        return this.namespace;
    }

    public String getPath() {
        return this.path;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof AzIdentifier)) {
            return false;
        }

        AzIdentifier other = (AzIdentifier) obj;
        return this.namespace.equals(other.namespace) && this.path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return 31 * this.namespace.hashCode() + this.path.hashCode();
    }

    @Override
    public String toString() {
        return this.namespace + ":" + this.path;
    }
}
