package mod.azure.azurelib.common.hitbox;

public enum AzHitboxCollider {

    NONE,
    SOLID,
    PLATFORM;

    public boolean collides() {
        return this != NONE;
    }
}
