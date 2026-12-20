import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

/** Writes the 3x4x3 structure (one stone block) that the game tests run in. */
public class MakeEmptyStructure {
    static DataOutputStream out;

    static void tag(int type, String name) throws IOException {
        out.writeByte(type);
        out.writeUTF(name);
    }

    static void ints(String name, int... values) throws IOException {
        tag(9, name);
        out.writeByte(3);
        out.writeInt(values.length);
        for (int v : values) out.writeInt(v);
    }

    public static void main(String[] args) throws IOException {
        Path path = Path.of(args[0]);
        Files.createDirectories(path.getParent());
        out = new DataOutputStream(new GZIPOutputStream(Files.newOutputStream(path)));
        tag(10, "");
        tag(3, "DataVersion");
        out.writeInt(3955);
        ints("size", 7, 8, 7);
        tag(9, "entities");
        out.writeByte(10);
        out.writeInt(0);
        tag(9, "palette");
        out.writeByte(10);
        out.writeInt(1);
        tag(8, "Name");
        out.writeUTF("minecraft:stone");
        out.writeByte(0);
        tag(9, "blocks");
        out.writeByte(10);
        out.writeInt(1);
        ints("pos", 1, 0, 1);
        tag(3, "state");
        out.writeInt(0);
        out.writeByte(0);
        out.writeByte(0);
        out.close();
    }
}
