package fi.dy.masa.eagler;

public class Color {
    public static float[] RGBtoHSB(int r, int g, int b, float[] hsb) {
        if (hsb == null) {
            hsb = new float[3];
        }
        int max = Math.max(r, Math.max(g, b));
        int min = Math.min(r, Math.min(g, b));
        float range = max - min;
        float hue = 0;
        if (range > 0) {
            if (r == max) {
                hue = (g - b) / range;
            } else if (g == max) {
                hue = 2 + (b - r) / range;
            } else {
                hue = 4 + (r - g) / range;
            }
            hue /= 6;
            if (hue < 0) {
                hue += 1;
            }
        }
        hsb[0] = hue;
        hsb[1] = max == 0 ? 0 : range / max;
        hsb[2] = max / 255f;
        return hsb;
    }

    public static int HSBtoRGB(float hue, float saturation, float brightness) {
        float h = (hue - (float) Math.floor(hue)) * 6;
        int side = (int) h;
        float f = h - side;
        float p = brightness * (1 - saturation);
        float q = brightness * (1 - saturation * f);
        float t = brightness * (1 - saturation * (1 - f));
        switch (side) {
            case 0:
                return rgb(brightness, t, p);
            case 1:
                return rgb(q, brightness, p);
            case 2:
                return rgb(p, brightness, t);
            case 3:
                return rgb(p, q, brightness);
            case 4:
                return rgb(t, p, brightness);
            default:
                return rgb(brightness, p, q);
        }
    }

    private static int rgb(float r, float g, float b) {
        return 0xFF000000 | (int) (r * 255 + 0.5f) << 16 | (int) (g * 255 + 0.5f) << 8 | (int) (b * 255 + 0.5f);
    }
}
