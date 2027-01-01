package mod.azure.azurelib.network;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;

import mod.azure.azurelib.util.math.BlockPos;

/**
 * Packet buffer used by AzureLib's packets and action codecs. Minecraft 1.6.4's {@code AzByteBuf} lacks most of the
 * helpers AzureLib uses (UUIDs, block positions, var-int strings without checked exceptions), so this small wrapper
 * provides them with the same names as later versions.
 */
public final class AzByteBuf {

    private byte[] data;

    private int readerIndex;

    private int writerIndex;

    public AzByteBuf() {
        this.data = new byte[64];
    }

    public AzByteBuf(byte[] data) {
        this.data = data;
        this.writerIndex = data.length;
    }

    public byte[] toByteArray() {
        return Arrays.copyOf(this.data, this.writerIndex);
    }

    public int readableBytes() {
        return this.writerIndex - this.readerIndex;
    }

    private void checkReadable(int count) {
        if (count < 0 || count > readableBytes()) {
            throw new IndexOutOfBoundsException(
                "Tried to read " + count + " bytes with " + readableBytes() + " remaining"
            );
        }
    }

    private void ensureWritable(int count) {
        if (this.writerIndex + count > this.data.length) {
            this.data = Arrays.copyOf(this.data, Math.max(this.data.length * 2, this.writerIndex + count));
        }
    }

    public AzByteBuf readBytes(byte[] target) {
        checkReadable(target.length);
        System.arraycopy(this.data, this.readerIndex, target, 0, target.length);
        this.readerIndex += target.length;
        return this;
    }

    public AzByteBuf writeBytes(byte[] source) {
        ensureWritable(source.length);
        System.arraycopy(source, 0, this.data, this.writerIndex, source.length);
        this.writerIndex += source.length;
        return this;
    }

    public byte readByte() {
        checkReadable(1);
        return this.data[this.readerIndex++];
    }

    public short readUnsignedByte() {
        return (short) (readByte() & 0xFF);
    }

    public AzByteBuf writeByte(int value) {
        ensureWritable(1);
        this.data[this.writerIndex++] = (byte) value;
        return this;
    }

    public boolean readBoolean() {
        return readByte() != 0;
    }

    public AzByteBuf writeBoolean(boolean value) {
        return writeByte(value ? 1 : 0);
    }

    public short readShort() {
        return (short) (readUnsignedByte() << 8 | readUnsignedByte());
    }

    public AzByteBuf writeShort(int value) {
        return writeByte(value >>> 8).writeByte(value);
    }

    public int readInt() {
        return (readShort() & 0xFFFF) << 16 | readShort() & 0xFFFF;
    }

    public AzByteBuf writeInt(int value) {
        return writeShort(value >>> 16).writeShort(value);
    }

    public long readLong() {
        return (readInt() & 0xFFFFFFFFL) << 32 | readInt() & 0xFFFFFFFFL;
    }

    public AzByteBuf writeLong(long value) {
        return writeInt((int) (value >>> 32)).writeInt((int) value);
    }

    public float readFloat() {
        return Float.intBitsToFloat(readInt());
    }

    public AzByteBuf writeFloat(float value) {
        return writeInt(Float.floatToRawIntBits(value));
    }

    public double readDouble() {
        return Double.longBitsToDouble(readLong());
    }

    public AzByteBuf writeDouble(double value) {
        return writeLong(Double.doubleToRawLongBits(value));
    }

    public int readVarInt() {
        int value = 0;
        int size = 0;
        byte b;

        do {
            b = this.readByte();
            value |= (b & 0x7F) << size++ * 7;

            if (size > 5) {
                throw new IllegalStateException("VarInt too big");
            }
        } while ((b & 0x80) == 0x80);

        return value;
    }

    public AzByteBuf writeVarInt(int value) {
        while ((value & -128) != 0) {
            this.writeByte(value & 0x7F | 0x80);
            value >>>= 7;
        }

        this.writeByte(value);
        return this;
    }

    public String readString(int maxLength) {
        int length = readVarInt();

        if (length > maxLength * 4L || length > readableBytes() || length < 0) {
            throw new IllegalStateException("Invalid string length " + length);
        }

        byte[] bytes = new byte[length];
        this.readBytes(bytes);
        String value = new String(bytes, StandardCharsets.UTF_8);

        if (value.length() > maxLength) {
            throw new IllegalStateException("String longer than " + maxLength);
        }

        return value;
    }

    public AzByteBuf writeString(String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(bytes.length);
        this.writeBytes(bytes);
        return this;
    }

    public UUID readUniqueId() {
        return new UUID(this.readLong(), this.readLong());
    }

    public AzByteBuf writeUniqueId(UUID uuid) {
        this.writeLong(uuid.getMostSignificantBits());
        this.writeLong(uuid.getLeastSignificantBits());
        return this;
    }

    public BlockPos readBlockPos() {
        return BlockPos.fromLong(this.readLong());
    }

    public AzByteBuf writeBlockPos(BlockPos pos) {
        this.writeLong(pos.toLong());
        return this;
    }

    public <T extends Enum<T>> T readEnumValue(Class<T> enumClass) {
        return enumClass.getEnumConstants()[readVarInt()];
    }

    public AzByteBuf writeEnumValue(Enum<?> value) {
        return writeVarInt(value.ordinal());
    }
}
