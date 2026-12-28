package fi.dy.masa.eagler;

import net.lax1dude.eaglercraft.v1_8.EagRuntime;
import net.lax1dude.eaglercraft.v1_8.internal.buffer.ByteBuffer;
import net.lax1dude.eaglercraft.v1_8.opengl.EaglercraftGPU;
import net.lax1dude.eaglercraft.v1_8.opengl.RealOpenGLEnums;

public class Screenshot {
    public static int[] takeSquare(int width, int height, int size) {
        int side = Math.min(width, height);
        int left = (width - side) / 2;
        int bottom = (height - side) / 2;
        ByteBuffer buffer = EagRuntime.allocateByteBuffer(width * height * 4);
        int[] pixels = new int[size * size];
        try {
            EaglercraftGPU.glReadPixels(0, 0, width, height, RealOpenGLEnums.GL_RGBA, RealOpenGLEnums.GL_UNSIGNED_BYTE, buffer);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    pixels[y * size + x] = average(buffer, width, left + x * side / size, left + (x + 1) * side / size,
                            bottom + (size - 1 - y) * side / size, bottom + (size - y) * side / size);
                }
            }
        } finally {
            EagRuntime.freeByteBuffer(buffer);
        }
        return pixels;
    }

    private static int average(ByteBuffer buffer, int width, int x1, int x2, int y1, int y2) {
        int r = 0;
        int g = 0;
        int b = 0;
        int count = 0;
        for (int y = y1; y < Math.max(y2, y1 + 1); y++) {
            for (int x = x1; x < Math.max(x2, x1 + 1); x++) {
                int at = (y * width + x) * 4;
                r += buffer.get(at) & 0xFF;
                g += buffer.get(at + 1) & 0xFF;
                b += buffer.get(at + 2) & 0xFF;
                count++;
            }
        }
        return 0xFF000000 | r / count << 16 | g / count << 8 | b / count;
    }
}
