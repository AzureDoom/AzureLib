package mod.azure.azurelib.hitbox;

public enum AzHitboxCollider {

    NONE,
    SOLID,
    PLATFORM;

    public boolean collides() {
        return this != NONE;
    }
}
