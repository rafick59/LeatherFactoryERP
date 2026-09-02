import java.awt.*;
import java.awt.font.TextAttribute;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.text.AttributedString;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Produit les PNG du logo Mégisserie North Africa a partir des memes primitives
 * geometriques que les SVG de frontend/public, sans dependance externe.
 *
 * <p>Les SVG restent la source de verite : ce generateur les transcrit pour les
 * usages qui n'acceptent pas de vectoriel (bureautique, impression, favicon iOS).
 * Le rendu utilise Segoe UI la ou les SVG demandent Manrope — les proportions du
 * symbole, elles, sont identiques au trace.
 *
 * <p>Regenerer apres toute retouche du symbole :
 *
 * <pre>java scripts/LogoGen.java frontend/public</pre>
 */
public class LogoGen {

    static final Color VERT_CLAIR = new Color(0x23, 0x7f, 0x65);
    static final Color VERT_SOMBRE = new Color(0x12, 0x48, 0x38);
    static final Color CREME = new Color(0xf4, 0xef, 0xe3);
    static final Color OR = new Color(0xc9, 0x92, 0x2f);

    public static void main(String[] args) throws Exception {
        File sortie = new File(args[0]);

        ecrire(marque(1024), new File(sortie, "logo-mna-mark.png"));
        ecrire(lockup(3, new Color(0x0d, 0x22, 0x1d), new Color(0x5f, 0x7a, 0x70)),
               new File(sortie, "logo-mna-light.png"));
        ecrire(lockup(3, new Color(0xf2, 0xf8, 0xf4), new Color(0x9d, 0xbd, 0xb0)),
               new File(sortie, "logo-mna-dark.png"));
    }

    static void ecrire(BufferedImage image, File cible) throws Exception {
        ImageIO.write(image, "png", cible);
        System.out.printf("  %-24s %d x %d  %,d octets%n",
                cible.getName(), image.getWidth(), image.getHeight(), cible.length());
    }

    /** Symbole seul, sur fond transparent. */
    static BufferedImage marque(int cote) {
        BufferedImage image = new BufferedImage(cote, cote, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = qualite(image);
        dessinerMarque(g, 0, 0, cote);
        g.dispose();
        return image;
    }

    /** Symbole + signature, sur fond transparent : la couleur du texte porte la variante. */
    static BufferedImage lockup(int echelle, Color titre, Color sous) {
        int largeur = 560 * echelle, hauteur = 128 * echelle;
        BufferedImage image = new BufferedImage(largeur, hauteur, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = qualite(image);
        g.scale(echelle, echelle);

        dessinerMarque(g, 16, 20, 88);

        texte(g, "Mégisserie North Africa", 134, 62, 35f, titre, -0.02f);
        texte(g, "M N A", 136, 90, 14f, sous, 0.45f);
        texte(g, "· Tannerie & mégisserie", 243, 90, 13f, sous, 0.03f);

        g.dispose();
        return image;
    }

    static void dessinerMarque(Graphics2D g, double x, double y, double taille) {
        Graphics2D h = (Graphics2D) g.create();
        h.translate(x, y);
        h.scale(taille / 64.0, taille / 64.0);

        h.setPaint(new GradientPaint(0, 0, VERT_CLAIR, 64, 64, VERT_SOMBRE));
        h.fill(new RoundRectangle2D.Double(0, 0, 64, 64, 30, 30));

        // Monogramme M : meme trace que le SVG.
        GeneralPath m = new GeneralPath();
        m.moveTo(17, 43.5);
        m.lineTo(17, 22);
        m.lineTo(32, 36.5);
        m.lineTo(47, 22);
        m.lineTo(47, 43.5);
        h.setColor(CREME);
        h.setStroke(new BasicStroke(6.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        h.draw(m);

        // Bande de cuir.
        h.setColor(OR);
        h.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        h.draw(new Line2D.Double(17, 51, 47, 51));

        h.dispose();
    }

    static void texte(Graphics2D g, String contenu, double x, double y, float taille, Color couleur, float tracking) {
        Font base = new Font("Segoe UI Semibold", Font.BOLD, Math.round(taille));
        if (!base.getFamily().toLowerCase().contains("segoe")) {
            base = new Font(Font.SANS_SERIF, Font.BOLD, Math.round(taille));
        }
        Font police = base.deriveFont(taille).deriveFont(Map.of(TextAttribute.TRACKING, tracking));
        AttributedString chaine = new AttributedString(contenu);
        chaine.addAttribute(TextAttribute.FONT, police);
        chaine.addAttribute(TextAttribute.FOREGROUND, couleur);
        g.drawString(chaine.getIterator(), (float) x, (float) y);
    }

    static Graphics2D qualite(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        return g;
    }
}
