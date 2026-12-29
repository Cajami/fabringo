import com.google.zxing.*;
import com.google.zxing.qrcode.*;
import com.google.zxing.qrcode.decoder.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.*;
import java.io.*;
import java.util.Map;
import javax.imageio.*;

class Cartillas {
  static Graphics2D g;
  static Color ink = Color.decode("#11234A");
  static void box(int x, int y, int w, int h, int r, String c) {
    g.setColor(Color.decode("#" + c));
    g.fillRoundRect(x, y, w, h, 2 * r, 2 * r);
  }
  static void label(String s, int x, int y, int size, String font, Color c) {
    g.setColor(c);
    g.setFont(new Font(font, Font.PLAIN, size));
    var b = g.getFont().createGlyphVector(g.getFontRenderContext(), s).getVisualBounds();
    g.drawString(s, (float) (x - b.getCenterX()), (float) (y - b.getCenterY()));
  }
  static void star(int x, int y, int s) {
    Path2D p = new Path2D.Double();
    p.moveTo(x, y - s);
    p.quadTo(x, y, x + s * .75, y);
    p.quadTo(x, y, x, y + s);
    p.quadTo(x, y, x - s * .75, y);
    p.quadTo(x, y, x, y - s);
    g.fill(p);
  }
  static void ball(int x, int y, int r, String c, String n, int angle) {
    var old = g.getTransform();
    g.translate(x, y);
    g.rotate(Math.toRadians(angle));
    g.scale(r / 60., r / 60.);
    Color base = Color.decode("#" + c);
    g.setPaint(new RadialGradientPaint(-19, -31, 95, new float[] {0, .48f, .83f, 1},
        new Color[] {base.brighter().brighter(), base, base.darker(), base.darker().darker()}));
    g.fillOval(-60, -60, 120, 120);
    g.setColor(new Color(255, 255, 255, 165));
    g.setStroke(new BasicStroke(6, 1, 1));
    g.drawArc(-51, -51, 102, 102, 102, 42);
    g.setColor(new Color(0, 0, 0, 55));
    g.fillOval(-36, -35, 78, 78);
    g.setColor(Color.WHITE);
    g.fillOval(-35, -34, 74, 74);
    label(n, 2, 3, n.length() == 1 ? 58 : 46, "Segoe UI Black", ink);
    g.setTransform(old);
  }
  static void sparkle(int x, int y, int r, String c) {
    g.setColor(Color.decode("#" + c));
    star(x, y, r);
  }
  public static void main(String[] args) throws Exception {
    var logo = ImageIO.read(
        new File("app/mobile/android/src/main/res/drawable-nodpi/fabringo_welcome_logo.png"));
    for (String line : java.nio.file.Files.readAllLines(java.nio.file.Path.of(args[0]))) {
      String[] entry = line.split(" ");
      String id = entry[0], payload = entry[1];
      if (!id.matches("FAB-[0-9]{7}") || !payload.matches("[0-9]{50}"))
        throw new IOException(id);
      var qr = new QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, 0, 0,
          Map.of(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M));
      int[][] nums = new int[5][5];
      for (int n = 0; n < 25; n++)
        nums[n / 5][n % 5] = Integer.parseInt(payload.substring(n * 2, n * 2 + 2));
      String[] colors = {"1763C9", "CC244A", "00865E", "DC5905", "7427BF"};
      var im = new BufferedImage(2000, 2800, 1);
      g = im.createGraphics();
      g.scale(2, 2);
      g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
      g.setRenderingHint(
          RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
      box(0, 0, 1000, 1400, 0, "FFFFFF");
      g.setClip(new RoundRectangle2D.Double(0, 0, 1000, 1400, 60, 60));
      box(0, 0, 1000, 1400, 30, "172952");
      box(5, 5, 990, 1390, 25, "FFFFFF");
      g.drawImage(logo, 315, 8, 370, 217, null);
      ball(93, 135, 55, "1566E4", "28", -16);
      ball(208, 83, 42, "CF2452", "16", 16);
      ball(789, 88, 44, "FF8800", "2", -16);
      ball(906, 137, 56, "7739D9", "29", 18);
      for (int a : new int[] {1, -1}) {
        sparkle(500 + a * 230, 153, 24, "FFAD08");
        sparkle(500 + a * 426, 46, 16, "FFAD08");
        sparkle(500 + a * 331, 173, 13, "00A085");
        sparkle(500 + a * 182, 51, 13, "4384DB");
      }
      for (int i = 0; i < 5; i++) {
        int x = 134 + 187 * i;
        Color col = Color.decode("#" + colors[i]);
        var f = new Font("Segoe UI Black", 0, 200);
        var v = f.createGlyphVector(g.getFontRenderContext(), "BINGO".substring(i, i + 1));
        var b = v.getVisualBounds();
        Shape letter = v.getOutline((float) (x - b.getCenterX()), (float) (302 - b.getCenterY()));

        g.setPaint(new GradientPaint(0, 230, col.brighter(), 0, 363, col.darker()));
        g.fill(letter);
        label((1 + i * 15) + " a " + (15 + i * 15), x, 421, 37, "Segoe UI Bold", ink);
        for (int j = 0; j < 5; j++) {
          int y = new int[] {531, 697, 884, 1071, 1237}[j];
          if (j == 2 && i == 2) {
            var pixels = (Graphics2D) g.create();
            pixels.translate(x, y);
            pixels.scale(.5, .5);
            pixels.setColor(Color.BLACK);
            int module = 13, offset = qr.getWidth() * module / 2;
            for (int u = 0; u < qr.getWidth(); u++)
              for (int t = 0; t < qr.getHeight(); t++)
                if (qr.get(u, t))
                  pixels.fillRect(u * module - offset, t * module - offset, module, module);
            pixels.dispose();
            continue;
          }

          g.setColor(col);
          g.fillOval(x - 79, y - 79, 158, 158);
          g.setColor(Color.WHITE);
          g.fillOval(x - 74, y - 74, 148, 148);
          label("" + nums[j][i], x, y, 101, "Segoe UI Bold", ink);
        }
      }
      box(344, 1321, 312, 59, 29, "122348");
      label(id, 500, 1350, 37, "Segoe UI Black", Color.WHITE);
      g.rotate(-Math.PI / 2);
      Color slate = Color.decode("#415270");
      label("JavierSoft", -1226, 32, 30, "Segoe UI Bold", ink);
      g.setColor(slate);
      g.fillOval(-1134, 28, 8, 8);
      label("github.com/cajami", -988, 32, 27, "Segoe UI Semibold", slate);
      g.rotate(Math.PI / 2);
      g.dispose();
      var path = new File("cartillas/imagenes/" + id + ".png");
      if (!path.exists()) {
        var temp = File.createTempFile("fabringo", ".tmp", path.getParentFile());
        ImageIO.write(im, "png", temp);
        java.nio.file.Files.move(temp.toPath(), path.toPath());
      }
      var img = ImageIO.read(path);
      if (img.getWidth() != 2000 || img.getHeight() != 2800)
        throw new IOException(id);
      for (int y = 0; y < 2800; y++) {
        if (!java.util.Arrays.equals(
                im.getRGB(0, y, 2000, 1, null, 0, 2000), img.getRGB(0, y, 2000, 1, null, 0, 2000)))
          throw new IOException("Imagen distinta: " + id);
      }
      var lum = new RGBLuminanceSource(428, 428, img.getRGB(802, 1554, 428, 428, null, 0, 428));
      var data = new QRCodeReader().decode(
          new BinaryBitmap(new com.google.zxing.common.HybridBinarizer(lum)),
          Map.of(DecodeHintType.PURE_BARCODE, true));
      if (!data.getText().equals(payload))
        throw new IOException(id);
      if (id.endsWith("0"))
        System.out.println(id);
    }
  }
}
