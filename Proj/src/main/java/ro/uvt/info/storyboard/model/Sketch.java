package ro.uvt.info.storyboard.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.util.Base64;
import java.util.List;

@Embeddable
public class Sketch implements StoryNode {

    public static final int WIDTH = 160;
    public static final int HEIGHT = 90;
    public static final int BYTES = WIDTH * HEIGHT / 8;

    @Column(name = "sketch_bits", length = 2400)
    private String bits;

    protected Sketch() {
    }

    private Sketch(String bits) {
        this.bits = bits;
    }

    public static Sketch fromBase64(String bits) {
        if (bits == null || bits.isBlank()) {
            throw new IllegalArgumentException("bits must not be empty");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(bits);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("bits must be valid base64");
        }
        if (decoded.length != BYTES) {
            throw new IllegalArgumentException(
                    "sketch must have " + WIDTH + "x" + HEIGHT + " cells (" + BYTES + " bytes), got " + decoded.length);
        }
        return new Sketch(bits);
    }

    public String getBits() {
        return bits;
    }

    public boolean isBlack(int x, int y) {
        if (x < 0 || x >= WIDTH || y < 0 || y >= HEIGHT) {
            throw new IllegalArgumentException("cell (" + x + ", " + y + ") is outside the grid");
        }
        int index = y * WIDTH + x;
        byte value = Base64.getDecoder().decode(bits)[index / 8];
        return (value & (0x80 >> (index % 8))) != 0;
    }

    public int blackCellCount() {
        int count = 0;
        for (byte value : Base64.getDecoder().decode(bits)) {
            count += Integer.bitCount(value & 0xFF);
        }
        return count;
    }

    @Override
    public String getLabel() {
        return "Sketch (" + blackCellCount() + " black cells)";
    }

    @Override
    public List<? extends StoryNode> getChildren() {
        return List.of();
    }

    @Override
    public void accept(StoryVisitor visitor) {
        visitor.visitSketch(this);
    }
}
