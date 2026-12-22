package widok;

import model.KategoriaSamolotu;
import model.Lot;
import model.LotniskoEPKK;
import model.PasStartowy;
import model.ProfilSpalania;
import model.RodzajOperacji;
import model.StatusLotu;
import model.StatusPasa;
import model.TypZagrozenia;
import model.ZdarzenieLosowe;
import silnik.SilnikSymulacji;
import silnik.SystemZadowolenia;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.ScrollPaneConstants;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Polygon;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.AffineTransform;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

public class WidokGraficzny2D extends JFrame implements ObserwatorSymulacji {
    private static final Color BG_MAIN = new Color(9, 15, 28);
    private static final Color BG_PANEL = new Color(18, 28, 46);
    private static final Color BG_CARD = new Color(27, 38, 58);
    private static final Color BG_CARD_SELECTED = new Color(34, 54, 84);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);

    private static final Color ACCENT_CYAN = new Color(56, 189, 248);
    private static final Color ACCENT_VIOLET = new Color(167, 139, 250);
    private static final Color ACCENT_GREEN = new Color(34, 197, 94);
    private static final Color ACCENT_AMBER = new Color(245, 158, 11);
    private static final Color ACCENT_RED = new Color(239, 68, 68);
    private static final Color ACCENT_GOLD = new Color(250, 204, 21);

    private static final int MINUTY_NA_TURE = 10;
    private static final int ANIM_INTERWAL_MS = 16; // ~60 FPS
    private static final String[] NAZWY_PREDKOSCI = {"PAUZA", "1x (5s)", "2x (2.5s)", "4x (1.25s)"};
    private static final int[] INTERWALY_MS = {0, 5000, 2500, 1250};
    private static final DateTimeFormatter FORMAT_CZASU = DateTimeFormatter.ofPattern("HH:mm");

    private static final String KARTA_AKTYWNE = "AKTYWNE";
    private static final String KARTA_HISTORIA = "HISTORIA";

    private final SilnikSymulacji silnik;
    private Timer animTimer;
    private long ostatniaKlatkaNs;
    private double czasAnimacjiSek = 0.0;
    private double akumulatorTuryMs = 0.0;
    private boolean autoSymulacjaAktywna = true;
    private boolean zapauzowanoPrzezWybor = false;
    private boolean pokazanoRaportKoncaDnia = false;
    private int indeksPredkosci = 1;

    private String wybranyNumerLotu = null;
    private String wskazanyNumerLotu = null;
    private String ostatniTekstOdliczania = "";

    private JLabel labelZegar;
    private JLabel labelOdliczanieTury;
    private JProgressBar pasekPostepuTury;
    private JLabel labelStatusPasa;
    private JLabel labelZadowolenie;
    private JLabel labelStatystyki;
    private JButton btnPredkoscMinus;
    private JButton btnPredkoscPlus;
    private JLabel labelPredkosc;
    private JButton btnPauzaWznow;
    private JButton btnWyslijEkipe;
    private JButton btnZglosFod;

    private JPanel panelZdarzenia;
    private JLabel labelOpisZdarzenia;
    private JButton btnAkcjaGlownaZdarzenia;
    private JButton btnRyzykujZdarzenie;
    private JButton btnPodsumowanieDnia;

    private PanelMapy2D panelMapy;
    private JLabel labelWybranyLot;
    private JButton btnQuickZgoda;
    private JButton btnQuickCzekaj;
    private JButton btnQuickDivert;
    private JButton btnQuickWyczysc;

    private CardLayout ukladZakladek;
    private JPanel panelZakladek;
    private JButton btnTabAktywne;
    private JButton btnTabHistoria;
    private String aktywnaZakladka = KARTA_AKTYWNE;

    private PanelListyScrollable panelListaAktywnych;
    private PanelListyScrollable panelListaHistorii;
    private JScrollPane scrollAktywne;
    private JScrollPane scrollHistoria;
    private final Map<String, JPanel> kartyLotow = new HashMap<>();
    private final Map<String, Color> bazoweObramowanieKart = new HashMap<>();

    private JTextArea poleLogow;

    public WidokGraficzny2D(SilnikSymulacji silnik) {
        super("EPKK Kraków-Balice — Symulator ATC 2D (60 FPS)");
        this.silnik = silnik;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1460, 860);
        setMinimumSize(new Dimension(1180, 700));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_MAIN);
        getContentPane().setLayout(new BorderLayout(0, 0));

        zbudujInterfejs();
        odswiezWidok(silnik.getLotnisko());

        this.ostatniaKlatkaNs = System.nanoTime();
        this.animTimer = new Timer(ANIM_INTERWAL_MS, e -> klatkaAnimacji());
        this.animTimer.setCoalesce(true);
        this.animTimer.start();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (animTimer != null) {
                    animTimer.stop();
                }
            }
        });
    }

    private void klatkaAnimacji() {
        long terazNs = System.nanoTime();
        double dtSek = (terazNs - ostatniaKlatkaNs) / 1_000_000_000.0;
        ostatniaKlatkaNs = terazNs;
        dtSek = Math.max(0.001, Math.min(0.05, dtSek));

        boolean czekaNaDecyzje = silnik.czyWymagaDecyzjiZdarzenia();
        int interwalMs = INTERWALY_MS[indeksPredkosci];
        boolean symulacjaBiegnie = autoSymulacjaAktywna && interwalMs > 0
                && !czekaNaDecyzje && !silnik.isDzienZakonczony();

        if (symulacjaBiegnie) {
            czasAnimacjiSek += dtSek;
            akumulatorTuryMs += dtSek * 1000.0;
            if (akumulatorTuryMs >= interwalMs) {
                akumulatorTuryMs = 0.0;
                silnik.wykonajKrok(MINUTY_NA_TURE);
            }
        }

        double postepTury = (interwalMs > 0)
                ? Math.max(0.0, Math.min(1.0, akumulatorTuryMs / interwalMs))
                : 0.0;

        aktualizujPasekOdliczania(czekaNaDecyzje, interwalMs, postepTury);
        if (symulacjaBiegnie) {
            panelMapy.aktualizujAnimacje(dtSek, postepTury);
        }
        panelMapy.repaint();
    }

    private void aktualizujPasekOdliczania(boolean czekaNaDecyzje, int interwalMs, double postepTury) {
        String tekst;
        int wartoscPaska;

        if (silnik.isDzienZakonczony()) {
            tekst = "KONIEC";
            wartoscPaska = 100;
            pasekPostepuTury.setForeground(ACCENT_GREEN);
        } else if (czekaNaDecyzje) {
            tekst = "DECYZJA!";
            wartoscPaska = 100;
            pasekPostepuTury.setForeground(ACCENT_RED);
        } else if (zapauzowanoPrzezWybor && !autoSymulacjaAktywna) {
            tekst = "PODGLĄD";
            wartoscPaska = (int) Math.round(postepTury * 100.0);
            pasekPostepuTury.setForeground(ACCENT_GOLD);
        } else if (!autoSymulacjaAktywna || interwalMs <= 0) {
            tekst = "PAUZA";
            wartoscPaska = (int) Math.round(postepTury * 100.0);
            pasekPostepuTury.setForeground(TEXT_MUTED);
        } else {
            double pozostaloSek = Math.max(0.0, (interwalMs - akumulatorTuryMs) / 1000.0);
            tekst = String.format(Locale.ROOT, "za %.1fs", pozostaloSek);
            wartoscPaska = (int) Math.round(postepTury * 100.0);
            pasekPostepuTury.setForeground(ACCENT_CYAN);
        }

        if (!tekst.equals(ostatniTekstOdliczania)) {
            ostatniTekstOdliczania = tekst;
            labelOdliczanieTury.setText(tekst);
        }
        if (pasekPostepuTury.getValue() != wartoscPaska) {
            pasekPostepuTury.setValue(wartoscPaska);
        }
    }

    private void zbudujInterfejs() {
        JPanel goraKontener = new JPanel();
        goraKontener.setLayout(new BoxLayout(goraKontener, BoxLayout.Y_AXIS));
        goraKontener.setBackground(BG_MAIN);
        goraKontener.setOpaque(true);
        goraKontener.add(zbudujPasekGorny());
        goraKontener.add(zbudujPasekZdarzenia());
        add(goraKontener, BorderLayout.NORTH);

        panelMapy = new PanelMapy2D();
        panelMapy.setMinimumSize(new Dimension(640, 420));

        JPanel kontenerMapy = new JPanel(new BorderLayout(0, 0));
        kontenerMapy.setBackground(BG_MAIN);
        kontenerMapy.setOpaque(true);
        kontenerMapy.add(panelMapy, BorderLayout.CENTER);
        kontenerMapy.add(zbudujPasekSzybkichAkcji(), BorderLayout.SOUTH);

        JPanel prawyPanel = zbudujPrawyPanel();
        prawyPanel.setMinimumSize(new Dimension(370, 420));

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, kontenerMapy, prawyPanel);
        split.setResizeWeight(0.65);
        split.setDividerSize(6);
        split.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, BORDER_COLOR));
        split.setBackground(BG_MAIN);
        split.setOpaque(true);
        add(split, BorderLayout.CENTER);

        add(zbudujPanelLogow(), BorderLayout.SOUTH);
    }

    private JPanel zbudujPasekGorny() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setBackground(BG_PANEL);
        bar.setOpaque(true);
        bar.setBorder(new EmptyBorder(8, 12, 8, 12));
        bar.setPreferredSize(new Dimension(100, 50));
        bar.setMinimumSize(new Dimension(100, 50));
        bar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));

        JPanel lewa = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        lewa.setOpaque(false);

        JLabel tytul = new JLabel("EPKK ATC");
        tytul.setFont(new Font("SansSerif", Font.BOLD, 15));
        tytul.setForeground(ACCENT_CYAN);
        lewa.add(tytul);

        labelZegar = new JLabel("08:00");
        labelZegar.setFont(new Font("Monospaced", Font.BOLD, 17));
        labelZegar.setForeground(TEXT_PRIMARY);
        labelZegar.setOpaque(true);
        labelZegar.setBackground(BG_MAIN);
        labelZegar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(3, 8, 3, 8)
        ));
        lewa.add(labelZegar);

        JPanel boxTura = new JPanel();
        boxTura.setLayout(new BoxLayout(boxTura, BoxLayout.Y_AXIS));
        boxTura.setOpaque(false);

        labelOdliczanieTury = new JLabel("za 5.0s", SwingConstants.CENTER);
        labelOdliczanieTury.setFont(new Font("Monospaced", Font.BOLD, 11));
        labelOdliczanieTury.setForeground(ACCENT_CYAN);
        labelOdliczanieTury.setAlignmentX(Component.LEFT_ALIGNMENT);

        pasekPostepuTury = new JProgressBar(0, 100);
        pasekPostepuTury.setPreferredSize(new Dimension(64, 6));
        pasekPostepuTury.setMaximumSize(new Dimension(64, 6));
        pasekPostepuTury.setBackground(BG_MAIN);
        pasekPostepuTury.setForeground(ACCENT_CYAN);
        pasekPostepuTury.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        pasekPostepuTury.setStringPainted(false);
        pasekPostepuTury.setAlignmentX(Component.LEFT_ALIGNMENT);

        boxTura.add(labelOdliczanieTury);
        boxTura.add(Box.createVerticalStrut(2));
        boxTura.add(pasekPostepuTury);
        lewa.add(boxTura);

        labelStatusPasa = new JLabel("PAS 07/25: WOLNY");
        labelStatusPasa.setFont(new Font("SansSerif", Font.BOLD, 11));
        labelStatusPasa.setOpaque(true);
        labelStatusPasa.setBorder(new EmptyBorder(5, 8, 5, 8));
        lewa.add(labelStatusPasa);

        labelZadowolenie = new JLabel("PAX: 80%");
        labelZadowolenie.setFont(new Font("Monospaced", Font.BOLD, 11));
        labelZadowolenie.setOpaque(true);
        labelZadowolenie.setBackground(new Color(20, 83, 45));
        labelZadowolenie.setForeground(new Color(187, 247, 208));
        labelZadowolenie.setBorder(new EmptyBorder(5, 8, 5, 8));
        lewa.add(labelZadowolenie);

        labelStatystyki = new JLabel("OK:0 | DIV:0 | AWR:0 | KOL:0");
        labelStatystyki.setFont(new Font("Monospaced", Font.PLAIN, 11));
        labelStatystyki.setForeground(TEXT_MUTED);
        lewa.add(labelStatystyki);

        JPanel prawa = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 0));
        prawa.setOpaque(false);

        btnPredkoscMinus = stworzPrzycisk("-", BG_CARD, TEXT_PRIMARY);
        btnPredkoscMinus.setPreferredSize(new Dimension(30, 30));
        btnPredkoscMinus.addActionListener(e -> zmienPredkosc(-1));
        prawa.add(btnPredkoscMinus);

        labelPredkosc = new JLabel(NAZWY_PREDKOSCI[indeksPredkosci], SwingConstants.CENTER);
        labelPredkosc.setPreferredSize(new Dimension(74, 30));
        labelPredkosc.setFont(new Font("Monospaced", Font.BOLD, 11));
        labelPredkosc.setForeground(TEXT_PRIMARY);
        prawa.add(labelPredkosc);

        btnPredkoscPlus = stworzPrzycisk("+", BG_CARD, TEXT_PRIMARY);
        btnPredkoscPlus.setPreferredSize(new Dimension(30, 30));
        btnPredkoscPlus.addActionListener(e -> zmienPredkosc(1));
        prawa.add(btnPredkoscPlus);

        btnPauzaWznow = stworzPrzycisk("Pauza", new Color(3, 105, 161), Color.WHITE);
        btnPauzaWznow.setPreferredSize(new Dimension(102, 30));
        btnPauzaWznow.addActionListener(e -> {
            zapauzowanoPrzezWybor = false;
            if (autoSymulacjaAktywna) {
                autoSymulacjaAktywna = false;
            } else if (!silnik.czyWymagaDecyzjiZdarzenia() && !silnik.isDzienZakonczony()) {
                if (indeksPredkosci == 0) {
                    indeksPredkosci = 1;
                }
                autoSymulacjaAktywna = true;
            }
            odswiezPrzyciskiTempa();
        });
        prawa.add(btnPauzaWznow);

        btnWyslijEkipe = stworzPrzycisk("Służby", new Color(180, 83, 9), Color.WHITE);
        btnWyslijEkipe.addActionListener(e -> silnik.wyslijEkipeNaPas());
        prawa.add(btnWyslijEkipe);

        btnZglosFod = stworzPrzycisk("FOD", new Color(185, 28, 28), Color.WHITE);
        btnZglosFod.addActionListener(e -> silnik.zglosFOD());
        prawa.add(btnZglosFod);

        bar.add(lewa, BorderLayout.CENTER);
        bar.add(prawa, BorderLayout.EAST);
        return bar;
    }

    private JPanel zbudujPasekZdarzenia() {
        panelZdarzenia = new JPanel(new BorderLayout(10, 0));
        panelZdarzenia.setBackground(new Color(14, 24, 39));
        panelZdarzenia.setOpaque(true);
        panelZdarzenia.setPreferredSize(new Dimension(100, 42));
        panelZdarzenia.setMinimumSize(new Dimension(100, 42));
        panelZdarzenia.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(5, 14, 5, 14)
        ));

        labelOpisZdarzenia = new JLabel("✓ Operacje normalne — brak aktywnych zagrożeń na pasie 07/25");
        labelOpisZdarzenia.setFont(new Font("SansSerif", Font.BOLD, 12));
        labelOpisZdarzenia.setForeground(new Color(134, 239, 172));

        JPanel akcje = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        akcje.setOpaque(false);

        btnAkcjaGlownaZdarzenia = stworzPrzycisk("Wyślij służby", new Color(220, 38, 38), Color.WHITE);
        btnAkcjaGlownaZdarzenia.addActionListener(e -> {
            silnik.decyzjaZamknijPasDlaZdarzenia();
            wznowPoDecyzji();
        });
        btnAkcjaGlownaZdarzenia.setVisible(false);

        btnRyzykujZdarzenie = stworzPrzycisk("Zostaw otwarty (Ryzykuj)", new Color(217, 119, 6), Color.WHITE);
        btnRyzykujZdarzenie.addActionListener(e -> {
            silnik.decyzjaIgnorujZdarzenie();
            wznowPoDecyzji();
        });
        btnRyzykujZdarzenie.setVisible(false);

        btnPodsumowanieDnia = stworzPrzycisk("Podsumowanie dnia", new Color(21, 128, 61), Color.WHITE);
        btnPodsumowanieDnia.addActionListener(e -> pokazOknoKoncaDnia());
        btnPodsumowanieDnia.setVisible(false);

        akcje.add(btnAkcjaGlownaZdarzenia);
        akcje.add(btnRyzykujZdarzenie);
        akcje.add(btnPodsumowanieDnia);

        panelZdarzenia.add(labelOpisZdarzenia, BorderLayout.CENTER);
        panelZdarzenia.add(akcje, BorderLayout.EAST);
        return panelZdarzenia;
    }

    private JPanel zbudujPasekSzybkichAkcji() {
        JPanel pasek = new JPanel(new BorderLayout(10, 0));
        pasek.setBackground(BG_PANEL);
        pasek.setOpaque(true);
        pasek.setPreferredSize(new Dimension(100, 38));
        pasek.setMinimumSize(new Dimension(100, 38));
        pasek.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                new EmptyBorder(4, 12, 4, 12)
        ));

        labelWybranyLot = new JLabel("LPM na samolocie: pauza i podgląd danych  •  PPM: szybkie menu ATC");
        labelWybranyLot.setFont(new Font("Monospaced", Font.PLAIN, 11));
        labelWybranyLot.setForeground(TEXT_MUTED);

        JPanel akcje = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        akcje.setOpaque(false);

        btnQuickZgoda = stworzPrzycisk("✓ Zgoda", new Color(21, 128, 61), Color.WHITE);
        btnQuickZgoda.addActionListener(e -> {
            if (wybranyNumerLotu != null) {
                silnik.dodajDoKolejkiZgod(wybranyNumerLotu);
            }
        });

        btnQuickCzekaj = stworzPrzycisk("Czekaj", new Color(71, 85, 105), TEXT_PRIMARY);
        btnQuickCzekaj.addActionListener(e -> {
            if (wybranyNumerLotu != null) {
                silnik.usunZKolejkiZgod(wybranyNumerLotu);
            }
        });

        btnQuickDivert = stworzPrzycisk("Divert", new Color(180, 83, 9), Color.WHITE);
        btnQuickDivert.addActionListener(e -> {
            if (wybranyNumerLotu != null) {
                silnik.przekierujLot(wybranyNumerLotu);
            }
        });

        btnQuickWyczysc = stworzPrzycisk("×", BG_CARD, TEXT_MUTED);
        btnQuickWyczysc.setPreferredSize(new Dimension(30, 26));
        btnQuickWyczysc.addActionListener(e -> wybierzLot(null, false));

        btnQuickZgoda.setVisible(false);
        btnQuickCzekaj.setVisible(false);
        btnQuickDivert.setVisible(false);
        btnQuickWyczysc.setVisible(false);

        akcje.add(btnQuickZgoda);
        akcje.add(btnQuickCzekaj);
        akcje.add(btnQuickDivert);
        akcje.add(btnQuickWyczysc);

        pasek.add(labelWybranyLot, BorderLayout.CENTER);
        pasek.add(akcje, BorderLayout.EAST);
        return pasek;
    }

    private JPanel zbudujPrawyPanel() {
        JPanel prawy = new JPanel(new BorderLayout(0, 0));
        prawy.setBackground(BG_MAIN);
        prawy.setOpaque(true);

        JPanel naglowekTabow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        naglowekTabow.setBackground(BG_PANEL);
        naglowekTabow.setOpaque(true);
        naglowekTabow.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_COLOR));

        btnTabAktywne = stworzPrzycisk("Aktywne (0)", new Color(2, 132, 199), Color.WHITE);
        btnTabAktywne.addActionListener(e -> przelaczZakladke(KARTA_AKTYWNE));

        btnTabHistoria = stworzPrzycisk("Archiwum (0)", BG_CARD, TEXT_MUTED);
        btnTabHistoria.addActionListener(e -> przelaczZakladke(KARTA_HISTORIA));

        naglowekTabow.add(btnTabAktywne);
        naglowekTabow.add(btnTabHistoria);

        ukladZakladek = new CardLayout();
        panelZakladek = new JPanel(ukladZakladek);
        panelZakladek.setBackground(BG_MAIN);
        panelZakladek.setOpaque(true);

        panelListaAktywnych = new PanelListyScrollable();
        panelListaAktywnych.setLayout(new BoxLayout(panelListaAktywnych, BoxLayout.Y_AXIS));
        panelListaAktywnych.setBackground(BG_MAIN);
        panelListaAktywnych.setOpaque(true);
        panelListaAktywnych.setBorder(new EmptyBorder(8, 8, 8, 8));

        scrollAktywne = new JScrollPane(panelListaAktywnych);
        scrollAktywne.setBorder(null);
        scrollAktywne.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollAktywne.getViewport().setBackground(BG_MAIN);
        scrollAktywne.getViewport().setOpaque(true);
        scrollAktywne.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollAktywne.getVerticalScrollBar().setUnitIncrement(18);

        panelListaHistorii = new PanelListyScrollable();
        panelListaHistorii.setLayout(new BoxLayout(panelListaHistorii, BoxLayout.Y_AXIS));
        panelListaHistorii.setBackground(BG_MAIN);
        panelListaHistorii.setOpaque(true);
        panelListaHistorii.setBorder(new EmptyBorder(8, 8, 8, 8));

        scrollHistoria = new JScrollPane(panelListaHistorii);
        scrollHistoria.setBorder(null);
        scrollHistoria.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollHistoria.getViewport().setBackground(BG_MAIN);
        scrollHistoria.getViewport().setOpaque(true);
        scrollHistoria.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);
        scrollHistoria.getVerticalScrollBar().setUnitIncrement(18);

        panelZakladek.add(scrollAktywne, KARTA_AKTYWNE);
        panelZakladek.add(scrollHistoria, KARTA_HISTORIA);

        prawy.add(naglowekTabow, BorderLayout.NORTH);
        prawy.add(panelZakladek, BorderLayout.CENTER);
        return prawy;
    }

    private void przelaczZakladke(String nazwa) {
        aktywnaZakladka = nazwa;
        ukladZakladek.show(panelZakladek, nazwa);
        boolean czyAktywne = KARTA_AKTYWNE.equals(nazwa);
        stylujPrzyciskZakladki(btnTabAktywne, czyAktywne);
        stylujPrzyciskZakladki(btnTabHistoria, !czyAktywne);
        panelZakladek.revalidate();
        panelZakladek.repaint();
    }

    private void stylujPrzyciskZakladki(JButton btn, boolean aktywny) {
        Color tlo = aktywny ? new Color(2, 132, 199) : BG_CARD;
        Color fg = aktywny ? Color.WHITE : TEXT_MUTED;
        btn.setBackground(tlo);
        btn.setForeground(fg);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(aktywny ? ACCENT_CYAN : BORDER_COLOR, 1),
                new EmptyBorder(5, 12, 5, 12)
        ));
    }

    private JPanel zbudujPanelLogow() {
        JPanel kontener = new JPanel(new BorderLayout());
        kontener.setBackground(BG_PANEL);
        kontener.setOpaque(true);
        kontener.setBorder(new EmptyBorder(5, 12, 7, 12));
        kontener.setPreferredSize(new Dimension(100, 108));

        JLabel naglowek = new JLabel("KOMUNIKATY ATC / DZIENNIK OPERACJI");
        naglowek.setFont(new Font("SansSerif", Font.BOLD, 11));
        naglowek.setForeground(TEXT_MUTED);
        naglowek.setBorder(new EmptyBorder(0, 0, 3, 0));

        poleLogow = new JTextArea();
        poleLogow.setEditable(false);
        poleLogow.setBackground(BG_MAIN);
        poleLogow.setForeground(new Color(203, 213, 225));
        poleLogow.setFont(new Font("Monospaced", Font.PLAIN, 12));
        poleLogow.setLineWrap(true);
        poleLogow.setWrapStyleWord(true);
        poleLogow.setBorder(new EmptyBorder(5, 8, 5, 8));

        JScrollPane scroll = new JScrollPane(poleLogow);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));
        scroll.getViewport().setScrollMode(JViewport.SIMPLE_SCROLL_MODE);

        kontener.add(naglowek, BorderLayout.NORTH);
        kontener.add(scroll, BorderLayout.CENTER);
        return kontener;
    }

    private void wznowPoDecyzji() {
        zapauzowanoPrzezWybor = false;
        if (indeksPredkosci > 0 && !silnik.isDzienZakonczony()) {
            autoSymulacjaAktywna = true;
            akumulatorTuryMs = 0.0;
        }
        odswiezPrzyciskiTempa();
    }

    private void zmienPredkosc(int delta) {
        zapauzowanoPrzezWybor = false;
        int nowy = Math.max(0, Math.min(NAZWY_PREDKOSCI.length - 1, indeksPredkosci + delta));
        indeksPredkosci = nowy;
        if (indeksPredkosci == 0) {
            autoSymulacjaAktywna = false;
        } else {
            int nowyInterwal = INTERWALY_MS[indeksPredkosci];
            akumulatorTuryMs = Math.min(akumulatorTuryMs, nowyInterwal * 0.99);
            if (!silnik.czyWymagaDecyzjiZdarzenia() && !silnik.isDzienZakonczony()) {
                autoSymulacjaAktywna = true;
            }
        }
        odswiezPrzyciskiTempa();
    }

    private void odswiezPrzyciskiTempa() {
        labelPredkosc.setText(NAZWY_PREDKOSCI[indeksPredkosci]);
        btnPredkoscMinus.setEnabled(indeksPredkosci > 0 && !silnik.isDzienZakonczony());
        btnPredkoscPlus.setEnabled(indeksPredkosci < NAZWY_PREDKOSCI.length - 1 && !silnik.isDzienZakonczony());

        if (silnik.isDzienZakonczony()) {
            btnPauzaWznow.setText("Koniec dnia");
            btnPauzaWznow.setEnabled(false);
        } else if (silnik.czyWymagaDecyzjiZdarzenia()) {
            btnPauzaWznow.setText("Decyzja!");
            btnPauzaWznow.setEnabled(false);
        } else {
            btnPauzaWznow.setEnabled(true);
            btnPauzaWznow.setText(autoSymulacjaAktywna ? "Pauza" : "Wznów");
        }
    }

    private void wybierzLot(String numerLotu, boolean przewinDoKarty) {
        this.wybranyNumerLotu = numerLotu;

        if (numerLotu != null) {
            if (autoSymulacjaAktywna) {
                autoSymulacjaAktywna = false;
                zapauzowanoPrzezWybor = true;
                odswiezPrzyciskiTempa();
            }
        } else if (zapauzowanoPrzezWybor) {
            zapauzowanoPrzezWybor = false;
            if (!silnik.czyWymagaDecyzjiZdarzenia() && !silnik.isDzienZakonczony() && indeksPredkosci > 0) {
                autoSymulacjaAktywna = true;
            }
            odswiezPrzyciskiTempa();
        }

        if (numerLotu != null && !KARTA_AKTYWNE.equals(aktywnaZakladka)) {
            przelaczZakladke(KARTA_AKTYWNE);
        }
        odswiezZaznaczenieKart();
        odswiezPasekSzybkichAkcji();

        if (przewinDoKarty && numerLotu != null) {
            SwingUtilities.invokeLater(() -> {
                JPanel karta = kartyLotow.get(numerLotu);
                if (karta != null && karta.getParent() == panelListaAktywnych) {
                    panelListaAktywnych.scrollRectToVisible(karta.getBounds());
                    scrollAktywne.getViewport().repaint();
                }
            });
        }
    }

    private void odswiezZaznaczenieKart() {
        for (Map.Entry<String, JPanel> entry : kartyLotow.entrySet()) {
            String numer = entry.getKey();
            JPanel karta = entry.getValue();
            boolean wybrany = numer.equalsIgnoreCase(wybranyNumerLotu);
            Color obram = wybrany ? ACCENT_GOLD : bazoweObramowanieKart.getOrDefault(numer, BORDER_COLOR);
            int grubosc = (wybrany || obram == ACCENT_GREEN) ? 2 : 1;

            karta.setBackground(wybrany ? BG_CARD_SELECTED : BG_CARD);
            karta.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(obram, grubosc),
                    new EmptyBorder(7, 9, 7, 9)
            ));
        }
        panelListaAktywnych.repaint();
    }

    private void odswiezPasekSzybkichAkcji() {
        Lot lot = (wybranyNumerLotu != null) ? silnik.getLotnisko().znajdzLot(wybranyNumerLotu) : null;
        if (lot == null) {
            wybranyNumerLotu = null;
            labelWybranyLot.setText("LPM na samolocie: pauza i podgląd danych  •  PPM: szybkie menu ATC");
            labelWybranyLot.setForeground(TEXT_MUTED);
            btnQuickZgoda.setVisible(false);
            btnQuickCzekaj.setVisible(false);
            btnQuickDivert.setVisible(false);
            btnQuickWyczysc.setVisible(false);
            return;
        }

        boolean czyPrzylot = lot.getKierunek() == RodzajOperacji.PRZYLOT;
        boolean naPasie = lot.getStatus() == StatusLotu.LADOWANIE || lot.getStatus() == StatusLotu.START;
        int poz = silnik.pobierzPozycjeWKolejce(lot);

        String info = lot.getNumerLotu() + " • " + lot.getSamolot().getModel()
                + " [" + lot.getSamolot().getProfil().getKategoria() + "]";
        if (czyPrzylot) {
            info += String.format(Locale.ROOT, " • %.0f kg", lot.getPaliwoKg());
        }
        if (lot.getOpoznienieMin() > 0) {
            info += " • +" + lot.getOpoznienieMin() + "m";
        }
        if (poz > 0) {
            info += " • #" + poz;
        }
        labelWybranyLot.setText(info);
        labelWybranyLot.setForeground(ACCENT_GOLD);

        btnQuickWyczysc.setVisible(true);
        if (naPasie) {
            btnQuickZgoda.setVisible(false);
            btnQuickCzekaj.setVisible(false);
            btnQuickDivert.setVisible(false);
        } else {
            btnQuickZgoda.setVisible(true);
            btnQuickZgoda.setEnabled(poz == 0);
            btnQuickZgoda.setText(poz > 0
                    ? ("Kolejka #" + poz)
                    : (czyPrzylot ? "✓ Zgoda (ląd.)" : "✓ Zgoda (start)"));
            btnQuickCzekaj.setVisible(true);
            btnQuickCzekaj.setEnabled(poz > 0);
            btnQuickDivert.setVisible(czyPrzylot);
        }
    }

    @Override
    public void aktualizuj(LotniskoEPKK lotnisko) {
        SwingUtilities.invokeLater(() -> odswiezWidok(lotnisko));
    }

    @Override
    public void zglosAlert(String komunikat) {
        SwingUtilities.invokeLater(() -> {
            poleLogow.append("[" + silnik.getZegar() + "] " + komunikat + "\n");
            poleLogow.setCaretPosition(poleLogow.getDocument().getLength());
        });
    }

    private void odswiezWidok(LotniskoEPKK lotnisko) {
        panelMapy.synchronizujZModelem(lotnisko);

        if (wybranyNumerLotu != null && lotnisko.znajdzLot(wybranyNumerLotu) == null) {
            wybranyNumerLotu = null;
            if (zapauzowanoPrzezWybor) {
                zapauzowanoPrzezWybor = false;
                if (!silnik.czyWymagaDecyzjiZdarzenia() && !silnik.isDzienZakonczony() && indeksPredkosci > 0) {
                    autoSymulacjaAktywna = true;
                }
            }
        }

        labelZegar.setText(silnik.getZegar().toString());
        PasStartowy pas = lotnisko.getPasStartowy();
        StatusPasa statusPasa = pas.getStatus();

        String tekstPasa = "PAS " + pas.getOznaczenie() + ": " + statusPasa;
        if (pas.getZajmujacyLot() != null) {
            tekstPasa += " (" + pas.getZajmujacyLot().getNumerLotu() + ")";
        } else if (silnik.getPozostaleTuryBlokady() > 0) {
            tekstPasa += " (" + silnik.getPozostaleTuryBlokady() + "t)";
        } else if (silnik.getPozostaleTuryZjawiska() > 0) {
            tekstPasa += " (zjaw. " + silnik.getPozostaleTuryZjawiska() + "t)";
        }
        labelStatusPasa.setText(tekstPasa);

        if (statusPasa == StatusPasa.WOLNY) {
            labelStatusPasa.setBackground(new Color(20, 83, 45));
            labelStatusPasa.setForeground(new Color(187, 247, 208));
        } else if (statusPasa == StatusPasa.ZAJETY) {
            labelStatusPasa.setBackground(new Color(120, 53, 15));
            labelStatusPasa.setForeground(new Color(254, 243, 199));
        } else {
            labelStatusPasa.setBackground(new Color(127, 29, 29));
            labelStatusPasa.setForeground(new Color(254, 202, 202));
        }

        boolean zablokowany = statusPasa == StatusPasa.ZABLOKOWANY_FOD || statusPasa == StatusPasa.ZAMKNIETY_WYPADEK;
        btnWyslijEkipe.setEnabled(zablokowany && !silnik.isEkipaWTrakcie() && silnik.isBlokadaWymagaSluzb());
        btnWyslijEkipe.setText(silnik.isEkipaWTrakcie()
                ? "Służby (" + silnik.getPozostaleTuryBlokady() + "t)"
                : (zablokowany ? "Wyślij (" + Math.max(1, silnik.getPozostaleTuryBlokady()) + "t)" : "Służby"));
        btnZglosFod.setEnabled(!zablokowany && !silnik.isDzienZakonczony());

        int liczAktywne = lotnisko.getAktywneLoty().size() + lotnisko.getKolejkaOdlotow().size();
        int liczHistoria = lotnisko.getZakonczoneLoty().size()
                + lotnisko.getPrzekierowaneLoty().size()
                + lotnisko.getZdarzeniaAwaryjne().size();

        labelStatystyki.setText(String.format(
                "OK:%d | DIV:%d | AWR:%d | KOL:%d",
                lotnisko.getZakonczoneLoty().size(),
                lotnisko.getPrzekierowaneLoty().size(),
                lotnisko.getZdarzeniaAwaryjne().size(),
                silnik.getKolejkaZgod().size()
        ));

        SystemZadowolenia sz = silnik.getSystemZadowolenia();
        int pct = sz.getZadowolenieProcent();
        String znakDelta = sz.getOstatniaZmiana() != 0.0
                ? String.format(Locale.ROOT, " (%+.0f%%)", sz.getOstatniaZmiana())
                : "";
        labelZadowolenie.setText("PAX: " + pct + "%" + znakDelta);
        if (pct >= 75) {
            labelZadowolenie.setBackground(new Color(20, 83, 45));
            labelZadowolenie.setForeground(new Color(187, 247, 208));
        } else if (pct >= 50) {
            labelZadowolenie.setBackground(new Color(120, 53, 15));
            labelZadowolenie.setForeground(new Color(254, 243, 199));
        } else {
            labelZadowolenie.setBackground(new Color(127, 29, 29));
            labelZadowolenie.setForeground(new Color(254, 202, 202));
        }

        btnTabAktywne.setText("Aktywne (" + liczAktywne + ")");
        btnTabHistoria.setText("Archiwum (" + liczHistoria + ")");

        ZdarzenieLosowe zdarzenie = silnik.getAktywneZdarzenie();
        if (silnik.isDzienZakonczony()) {
            autoSymulacjaAktywna = false;
            zapauzowanoPrzezWybor = false;
            panelZdarzenia.setBackground(new Color(20, 83, 45));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, ACCENT_GREEN),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            labelOpisZdarzenia.setForeground(new Color(220, 252, 231));
            labelOpisZdarzenia.setText("✓ KONIEC DNIA OPERACYJNEGO EPKK (" + silnik.getZegar()
                    + ") — Zadowolenie pasażerów: " + pct + "% | Ocena: " + sz.getOcenaKoncowa());
            btnAkcjaGlownaZdarzenia.setVisible(false);
            btnRyzykujZdarzenie.setVisible(false);
            btnPodsumowanieDnia.setVisible(true);

            if (!pokazanoRaportKoncaDnia) {
                pokazanoRaportKoncaDnia = true;
                SwingUtilities.invokeLater(this::pokazOknoKoncaDnia);
            }
        } else if (silnik.czyWymagaDecyzjiZdarzenia() && zdarzenie != null) {
            autoSymulacjaAktywna = false;
            zapauzowanoPrzezWybor = false;
            akumulatorTuryMs = 0.0;
            boolean wymagaSluzb = zdarzenie.isWymagaSluzb();
            panelZdarzenia.setBackground(wymagaSluzb ? new Color(127, 29, 29) : new Color(120, 53, 15));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, wymagaSluzb ? ACCENT_RED : ACCENT_AMBER),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            String zakres = (zdarzenie.getMinTury() == zdarzenie.getMaxTury())
                    ? (zdarzenie.getMinTury() + " tur")
                    : (zdarzenie.getMinTury() + "-" + zdarzenie.getMaxTury() + " tur");
            labelOpisZdarzenia.setForeground(new Color(254, 243, 199));
            labelOpisZdarzenia.setText("[!] " + zdarzenie.getNazwa() + " (" + zakres + ") — wybierz decyzję ATC!");
            btnAkcjaGlownaZdarzenia.setText(wymagaSluzb ? "Wyślij służby" : "Poczekaj (auto-tury)");
            btnAkcjaGlownaZdarzenia.setBackground(wymagaSluzb ? new Color(220, 38, 38) : new Color(3, 105, 161));
            btnAkcjaGlownaZdarzenia.setVisible(true);
            btnRyzykujZdarzenie.setVisible(true);
            btnPodsumowanieDnia.setVisible(false);
        } else if (silnik.czyRyzykoZaakceptowane() && zdarzenie != null) {
            panelZdarzenia.setBackground(new Color(120, 53, 15));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, ACCENT_AMBER),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            labelOpisZdarzenia.setForeground(new Color(254, 243, 199));
            labelOpisZdarzenia.setText("[!] RYZYKO AKTYWNE: " + zdarzenie.getNazwa()
                    + (silnik.getPozostaleTuryZjawiska() > 0 ? " (pozostało " + silnik.getPozostaleTuryZjawiska() + " tur)" : ""));
            btnAkcjaGlownaZdarzenia.setVisible(false);
            btnRyzykujZdarzenie.setVisible(false);
            btnPodsumowanieDnia.setVisible(false);
        } else if (zablokowany) {
            String ekipa = silnik.getNazwaAktywnejEkipy() != null ? silnik.getNazwaAktywnejEkipy() : "Służby pasa";
            panelZdarzenia.setBackground(new Color(88, 28, 28));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, ACCENT_RED),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            labelOpisZdarzenia.setForeground(new Color(254, 202, 202));
            labelOpisZdarzenia.setText("Pas zamknięty: " + ekipa + " — pozostało " + silnik.getPozostaleTuryBlokady() + " tur"
                    + (silnik.isEkipaWTrakcie() ? " (w toku)." : " (kliknij „Wyślij” na górze)."));
            btnAkcjaGlownaZdarzenia.setVisible(false);
            btnRyzykujZdarzenie.setVisible(false);
            btnPodsumowanieDnia.setVisible(false);
        } else if (silnik.getPozostaleTuryZjawiska() > 0 && zdarzenie != null) {
            panelZdarzenia.setBackground(new Color(30, 58, 95));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, ACCENT_CYAN),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            labelOpisZdarzenia.setForeground(new Color(186, 230, 253));
            labelOpisZdarzenia.setText("Oczekiwanie: " + zdarzenie.getNazwa() + " — pozostało "
                    + silnik.getPozostaleTuryZjawiska() + " tur.");
            btnAkcjaGlownaZdarzenia.setVisible(false);
            btnRyzykujZdarzenie.setVisible(false);
            btnPodsumowanieDnia.setVisible(false);
        } else {
            panelZdarzenia.setBackground(new Color(14, 24, 39));
            panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_COLOR),
                    new EmptyBorder(5, 14, 5, 14)
            ));
            labelOpisZdarzenia.setForeground(new Color(134, 239, 172));
            labelOpisZdarzenia.setText("✓ Operacje normalne — brak aktywnych zagrożeń na pasie 07/25");
            btnAkcjaGlownaZdarzenia.setVisible(false);
            btnRyzykujZdarzenie.setVisible(false);
            btnPodsumowanieDnia.setVisible(false);
        }
        panelZdarzenia.revalidate();
        panelZdarzenia.repaint();

        odswiezPrzyciskiTempa();
        przebudujListeAktywnych(lotnisko);
        przebudujListeHistorii(lotnisko);
        odswiezPasekSzybkichAkcji();
    }

    private void pokazOknoKoncaDnia() {
        SystemZadowolenia sz = silnik.getSystemZadowolenia();
        int pct = sz.getZadowolenieProcent();
        String ocena = sz.getOcenaKoncowa();

        Color kolorOceny = switch (ocena) {
            case "S", "A" -> ACCENT_GREEN;
            case "B", "C" -> ACCENT_AMBER;
            default -> ACCENT_RED;
        };

        JDialog dialog = new JDialog(this, "Koniec dnia — Podsumowanie zmiany EPKK", true);
        dialog.setSize(560, 560);
        dialog.setLocationRelativeTo(this);
        dialog.setResizable(false);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(BG_MAIN);
        root.setBorder(new EmptyBorder(18, 20, 16, 20));

        JPanel gora = new JPanel(new BorderLayout(12, 6));
        gora.setBackground(BG_PANEL);
        gora.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(kolorOceny, 2),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JPanel tekstGora = new JPanel();
        tekstGora.setLayout(new BoxLayout(tekstGora, BoxLayout.Y_AXIS));
        tekstGora.setOpaque(false);

        JLabel tytul = new JLabel("KONIEC DNIA OPERACYJNEGO (" + silnik.getZegar() + ")");
        tytul.setFont(new Font("SansSerif", Font.BOLD, 16));
        tytul.setForeground(ACCENT_CYAN);

        JLabel podtytul = new JLabel(sz.getOpisOceny());
        podtytul.setFont(new Font("SansSerif", Font.PLAIN, 13));
        podtytul.setForeground(TEXT_PRIMARY);

        JProgressBar pasekPax = new JProgressBar(0, 100);
        pasekPax.setValue(pct);
        pasekPax.setStringPainted(true);
        pasekPax.setString("Zadowolenie pasażerów: " + pct + "%");
        pasekPax.setFont(new Font("Monospaced", Font.BOLD, 12));
        pasekPax.setBackground(BG_MAIN);
        pasekPax.setForeground(kolorOceny);
        pasekPax.setPreferredSize(new Dimension(280, 22));
        pasekPax.setAlignmentX(Component.LEFT_ALIGNMENT);

        tekstGora.add(tytul);
        tekstGora.add(Box.createVerticalStrut(4));
        tekstGora.add(podtytul);
        tekstGora.add(Box.createVerticalStrut(10));
        tekstGora.add(pasekPax);

        JLabel badgeOcena = new JLabel(ocena, SwingConstants.CENTER);
        badgeOcena.setPreferredSize(new Dimension(72, 72));
        badgeOcena.setFont(new Font("Monospaced", Font.BOLD, 38));
        badgeOcena.setForeground(kolorOceny);
        badgeOcena.setOpaque(true);
        badgeOcena.setBackground(BG_MAIN);
        badgeOcena.setBorder(BorderFactory.createLineBorder(kolorOceny, 2));

        gora.add(tekstGora, BorderLayout.CENTER);
        gora.add(badgeOcena, BorderLayout.EAST);

        JPanel staty = new JPanel(new GridLayout(4, 2, 10, 8));
        staty.setOpaque(false);
        staty.add(stworzKafelStatystyki("Lądowania / Starty",
                sz.getLiczbaLadowan() + " / " + sz.getLiczbaStartow(), ACCENT_CYAN));
        staty.add(stworzKafelStatystyki("Obsłużeni pasażerowie",
                "~" + sz.getObsluzeniPasazerowie() + " os.", ACCENT_GREEN));
        staty.add(stworzKafelStatystyki("Punktualne / Opóźnione",
                sz.getLiczbaNaCzas() + " / " + sz.getLiczbaOpoznionych(), TEXT_PRIMARY));
        staty.add(stworzKafelStatystyki("Średnie opóźnienie",
                String.format(Locale.ROOT, "%.1f min", sz.getSrednieOpoznienieMin()), ACCENT_AMBER));
        staty.add(stworzKafelStatystyki("Przekierowania (Divert)",
                String.valueOf(sz.getLiczbaDivertow()),
                sz.getLiczbaDivertow() > 0 ? ACCENT_AMBER : ACCENT_GREEN));
        staty.add(stworzKafelStatystyki("Odejścia na 2. krąg",
                String.valueOf(sz.getLiczbaDrugichKragow()), TEXT_PRIMARY));
        staty.add(stworzKafelStatystyki("Wypadki / Katastrofy",
                String.valueOf(sz.getLiczbaWypadkow()),
                sz.getLiczbaWypadkow() > 0 ? ACCENT_RED : ACCENT_GREEN));
        staty.add(stworzKafelStatystyki("Zadowolenie końcowe",
                pct + "% (Ocena " + ocena + ")", kolorOceny));

        JTextArea logZmian = new JTextArea();
        logZmian.setEditable(false);
        logZmian.setBackground(BG_PANEL);
        logZmian.setForeground(new Color(203, 213, 225));
        logZmian.setFont(new Font("Monospaced", Font.PLAIN, 11));
        logZmian.setBorder(new EmptyBorder(6, 8, 6, 8));
        for (String wpis : sz.getHistoriaZmian()) {
            logZmian.append(" • " + wpis + "\n");
        }
        JScrollPane scrollLog = new JScrollPane(logZmian);
        scrollLog.setBorder(BorderFactory.createTitledBorder(
                BorderFactory.createLineBorder(BORDER_COLOR),
                "Przebieg oceny pasażerów",
                0, 0, new Font("SansSerif", Font.BOLD, 11), TEXT_MUTED
        ));
        scrollLog.setPreferredSize(new Dimension(500, 140));

        JPanel srodek = new JPanel(new BorderLayout(0, 10));
        srodek.setOpaque(false);
        srodek.add(staty, BorderLayout.NORTH);
        srodek.add(scrollLog, BorderLayout.CENTER);

        JPanel dol = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        dol.setOpaque(false);

        JButton btnZostan = stworzPrzycisk("Podgląd radaru / archiwum", BG_CARD, TEXT_PRIMARY);
        btnZostan.addActionListener(e -> dialog.dispose());

        JButton btnZamknij = stworzPrzycisk("Zakończ symulator", new Color(2, 132, 199), Color.WHITE);
        btnZamknij.addActionListener(e -> System.exit(0));

        dol.add(btnZostan);
        dol.add(btnZamknij);

        root.add(gora, BorderLayout.NORTH);
        root.add(srodek, BorderLayout.CENTER);
        root.add(dol, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.setVisible(true);
    }

    private JPanel stworzKafelStatystyki(String etykieta, String wartosc, Color kolorWartosci) {
        JPanel kafel = new JPanel(new BorderLayout(4, 2));
        kafel.setBackground(BG_CARD);
        kafel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(6, 10, 6, 10)
        ));
        JLabel lNazwa = new JLabel(etykieta);
        lNazwa.setFont(new Font("SansSerif", Font.PLAIN, 10));
        lNazwa.setForeground(TEXT_MUTED);

        JLabel lWart = new JLabel(wartosc);
        lWart.setFont(new Font("Monospaced", Font.BOLD, 13));
        lWart.setForeground(kolorWartosci);

        kafel.add(lNazwa, BorderLayout.NORTH);
        kafel.add(lWart, BorderLayout.CENTER);
        return kafel;
    }

    private void przebudujListeAktywnych(LotniskoEPKK lotnisko) {
        panelListaAktywnych.removeAll();
        kartyLotow.clear();
        bazoweObramowanieKart.clear();

        List<Lot> przyloty = lotnisko.getAktywneLoty();
        List<Lot> odloty = lotnisko.getKolejkaOdlotow();

        panelListaAktywnych.add(stworzNaglowekSekcji("PRZYLOTY (" + przyloty.size() + ")", ACCENT_CYAN));
        if (przyloty.isEmpty()) {
            panelListaAktywnych.add(stworzPustyKomunikat(
                    silnik.isDzienZakonczony()
                            ? "Wszystkie przyloty obsłużone — koniec dnia."
                            : "Brak aktywnych przylotów — radar czeka na ruch."
            ));
        } else {
            for (Lot lot : przyloty) {
                panelListaAktywnych.add(stworzKarteLotu(lot));
                panelListaAktywnych.add(Box.createVerticalStrut(7));
            }
        }

        panelListaAktywnych.add(Box.createVerticalStrut(10));
        panelListaAktywnych.add(stworzNaglowekSekcji("ODLOTY / KOLEJKA DO STARTU (" + odloty.size() + ")", ACCENT_VIOLET));
        if (odloty.isEmpty()) {
            panelListaAktywnych.add(stworzPustyKomunikat("Brak oczekujących odlotów."));
        } else {
            for (Lot lot : odloty) {
                panelListaAktywnych.add(stworzKarteLotu(lot));
                panelListaAktywnych.add(Box.createVerticalStrut(7));
            }
        }

        panelListaAktywnych.add(Box.createVerticalGlue());
        odswiezZaznaczenieKart();
        panelListaAktywnych.revalidate();
        scrollAktywne.getViewport().repaint();
    }

    private void przebudujListeHistorii(LotniskoEPKK lotnisko) {
        panelListaHistorii.removeAll();
        dodajSekcjeHistorii("ZAKOŃCZONE (" + lotnisko.getZakonczoneLoty().size() + ")", lotnisko.getZakonczoneLoty(), ACCENT_GREEN);
        dodajSekcjeHistorii("PRZEKIEROWANE / DIVERT (" + lotnisko.getPrzekierowaneLoty().size() + ")", lotnisko.getPrzekierowaneLoty(), ACCENT_AMBER);
        dodajSekcjeHistorii("WYPADKI / AWARIE (" + lotnisko.getZdarzeniaAwaryjne().size() + ")", lotnisko.getZdarzeniaAwaryjne(), ACCENT_RED);
        panelListaHistorii.add(Box.createVerticalGlue());
        panelListaHistorii.revalidate();
        scrollHistoria.getViewport().repaint();
    }

    private void dodajSekcjeHistorii(String tytul, List<Lot> lista, Color kolor) {
        panelListaHistorii.add(stworzNaglowekSekcji(tytul, kolor));
        if (lista.isEmpty()) {
            panelListaHistorii.add(stworzPustyKomunikat("(brak)"));
        } else {
            for (Lot lot : lista) {
                JLabel wpis = new JLabel("  • " + lot.toString());
                wpis.setFont(new Font("Monospaced", Font.PLAIN, 11));
                wpis.setForeground(TEXT_PRIMARY);
                wpis.setAlignmentX(Component.LEFT_ALIGNMENT);
                wpis.setBorder(new EmptyBorder(3, 4, 3, 4));
                panelListaHistorii.add(wpis);
            }
        }
        panelListaHistorii.add(Box.createVerticalStrut(10));
    }

    private JPanel stworzKarteLotu(Lot lot) {
        boolean czyPrzylot = lot.getKierunek() == RodzajOperacji.PRZYLOT;
        boolean naPasie = lot.getStatus() == StatusLotu.LADOWANIE || lot.getStatus() == StatusLotu.START;
        int pozKolejki = silnik.pobierzPozycjeWKolejce(lot);

        Color obramowanie = BORDER_COLOR;
        if (naPasie) {
            obramowanie = ACCENT_GREEN;
        } else if (czyPrzylot && lot.czyWymagaDivertu(lot.getSamolot().getProfil())) {
            obramowanie = ACCENT_RED;
        } else if (pozKolejki > 0) {
            obramowanie = ACCENT_CYAN;
        }

        JPanel karta = new JPanel(new BorderLayout(6, 4));
        karta.setBackground(BG_CARD);
        karta.setOpaque(true);
        karta.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        karta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(obramowanie, naPasie ? 2 : 1),
                new EmptyBorder(7, 9, 7, 9)
        ));
        karta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 102));
        karta.setAlignmentX(Component.LEFT_ALIGNMENT);

        karta.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                wybierzLot(lot.getNumerLotu(), false);
            }
        });

        kartyLotow.put(lot.getNumerLotu(), karta);
        bazoweObramowanieKart.put(lot.getNumerLotu(), obramowanie);

        JPanel gora = new JPanel(new BorderLayout(6, 0));
        gora.setOpaque(false);

        String opoznienieTxt = lot.getOpoznienieMin() > 0 ? " (+" + lot.getOpoznienieMin() + "m)" : "";
        String kierunekTag = czyPrzylot ? "▼ PRZYLOT" : "▲ ODLOT";
        JLabel lewyNaglowek = new JLabel(lot.getNumerLotu() + "  " + kierunekTag + " "
                + lot.getPlanowanyCzas().format(FORMAT_CZASU) + opoznienieTxt);
        lewyNaglowek.setFont(new Font("SansSerif", Font.BOLD, 12));
        lewyNaglowek.setForeground(czyPrzylot ? ACCENT_CYAN : ACCENT_VIOLET);

        JLabel statusLabel = new JLabel(lot.getStatus().name());
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 10));
        statusLabel.setForeground(naPasie ? ACCENT_GREEN : TEXT_MUTED);

        gora.add(lewyNaglowek, BorderLayout.WEST);
        gora.add(statusLabel, BorderLayout.EAST);

        JPanel srodek = new JPanel(new BorderLayout(6, 0));
        srodek.setOpaque(false);

        JLabel infoSamolot = new JLabel(lot.getSamolot().getZnakWywolawczy() + " • "
                + lot.getSamolot().getModel() + " [" + lot.getSamolot().getProfil().getKategoria() + "]");
        infoSamolot.setFont(new Font("SansSerif", Font.PLAIN, 11));
        infoSamolot.setForeground(TEXT_PRIMARY);
        srodek.add(infoSamolot, BorderLayout.WEST);

        if (czyPrzylot) {
            srodek.add(stworzWskaznikPaliwa(lot), BorderLayout.EAST);
        }

        JPanel dol = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        dol.setOpaque(false);

        if (naPasie) {
            JLabel aktywny = new JLabel("● OPERACJA NA PASIE W TOKU");
            aktywny.setFont(new Font("SansSerif", Font.BOLD, 11));
            aktywny.setForeground(ACCENT_GREEN);
            dol.add(aktywny);
        } else {
            String tekstZgody = czyPrzylot ? "Zgoda (ląd.)" : "Zgoda (start)";
            if (pozKolejki > 0) {
                JButton btnWKolejce = stworzPrzycisk("Kolejka #" + pozKolejki, new Color(3, 105, 161), Color.WHITE);
                btnWKolejce.setEnabled(false);
                dol.add(btnWKolejce);
            } else {
                JButton btnZgoda = stworzPrzycisk("✓ " + tekstZgody, new Color(21, 128, 61), Color.WHITE);
                btnZgoda.addActionListener(e -> silnik.dodajDoKolejkiZgod(lot.getNumerLotu()));
                dol.add(btnZgoda);
            }

            JButton btnCzekaj = stworzPrzycisk(
                    pozKolejki > 0 ? "Zdejmij" : "Czekaj",
                    new Color(71, 85, 105),
                    TEXT_PRIMARY
            );
            btnCzekaj.setEnabled(pozKolejki > 0);
            btnCzekaj.addActionListener(e -> silnik.usunZKolejkiZgod(lot.getNumerLotu()));
            dol.add(btnCzekaj);

            if (czyPrzylot) {
                JButton btnDivert = stworzPrzycisk("Divert", new Color(180, 83, 9), Color.WHITE);
                btnDivert.addActionListener(e -> silnik.przekierujLot(lot.getNumerLotu()));
                dol.add(btnDivert);
            }
        }

        karta.add(gora, BorderLayout.NORTH);
        karta.add(srodek, BorderLayout.CENTER);
        karta.add(dol, BorderLayout.SOUTH);
        return karta;
    }

    private JLabel stworzWskaznikPaliwa(Lot lot) {
        double paliwo = lot.getPaliwoKg();
        ProfilSpalania profil = lot.getSamolot().getProfil();
        double divert = profil.getSpalanieDivertKg();
        double ostrzezenie = divert + 2.0 * profil.getSpalanieHoldingKgNaKrok();

        Color tlo;
        Color tekst;
        String napis;

        if (paliwo <= divert) {
            tlo = new Color(153, 27, 27);
            tekst = new Color(254, 226, 226);
            napis = String.format(Locale.ROOT, " [!] %.0f kg ", paliwo);
        } else if (paliwo <= ostrzezenie) {
            tlo = new Color(146, 64, 14);
            tekst = new Color(254, 243, 199);
            napis = String.format(Locale.ROOT, " %.0f kg ", paliwo);
        } else {
            tlo = new Color(22, 101, 52);
            tekst = new Color(220, 252, 231);
            napis = String.format(Locale.ROOT, " %.0f kg ", paliwo);
        }

        JLabel badge = new JLabel(napis);
        badge.setFont(new Font("Monospaced", Font.BOLD, 11));
        badge.setOpaque(true);
        badge.setBackground(tlo);
        badge.setForeground(tekst);
        badge.setBorder(BorderFactory.createLineBorder(paliwo <= divert ? ACCENT_RED : BORDER_COLOR, 1));
        return badge;
    }

    private JLabel stworzNaglowekSekcji(String tekst, Color kolor) {
        JLabel label = new JLabel(tekst);
        label.setFont(new Font("SansSerif", Font.BOLD, 11));
        label.setForeground(kolor);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(3, 2, 5, 2));
        return label;
    }

    private JLabel stworzPustyKomunikat(String tekst) {
        JLabel label = new JLabel("  " + tekst);
        label.setFont(new Font("SansSerif", Font.ITALIC, 11));
        label.setForeground(TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(2, 2, 5, 2));
        return label;
    }

    private JButton stworzPrzycisk(String tekst, Color tlo, Color kolorTekstu) {
        JButton btn = new JButton(tekst);
        btn.setFont(new Font("SansSerif", Font.BOLD, 11));
        btn.setBackground(tlo);
        btn.setForeground(kolorTekstu);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tlo.brighter(), 1),
                new EmptyBorder(4, 9, 4, 9)
        ));
        return btn;
    }

    private static class PanelListyScrollable extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visibleRect, int orientation, int direction) {
            return 120;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // =========================================================================
    // STRUKTURY STANU WIZUALNEGO I EFEKTÓW (60 FPS)
    // =========================================================================
    private enum TypOutro {
        LANDED_ROLLOUT,
        TAKEOFF_CLIMB,
        DIVERT_OUT
    }

    private static class StanWizualny {
        Lot lot;
        double x;
        double y;
        double katRad;
        double docelowyX;
        double docelowyY;
        double docelowyKatRad;
        double renderX;
        double renderY;
        double renderKatRad;
        double promienTrafienia;
        double fazaOrbity;
        double wysokoscCienia;
        int pozycjaKolejki;
        boolean naPasie;
        boolean wHoldingu;
        boolean holdingGora;
        boolean zainicjalizowany;
    }

    private static class OutroLot {
        final String numerLotu;
        final KategoriaSamolotu kategoria;
        final TypOutro typ;
        final double startX;
        final double startY;
        final double startKat;
        double wiekSek;
        final double czasTrwaniaSek;

        OutroLot(String numerLotu, KategoriaSamolotu kategoria, TypOutro typ,
                 double startX, double startY, double startKat, double czasTrwaniaSek) {
            this.numerLotu = numerLotu;
            this.kategoria = kategoria;
            this.typ = typ;
            this.startX = startX;
            this.startY = startY;
            this.startKat = startKat;
            this.czasTrwaniaSek = czasTrwaniaSek;
            this.wiekSek = 0.0;
        }
    }

    private static class EfektWybuchu {
        final double x;
        final double y;
        final String numerLotu;
        double wiekSek;
        final double czasTrwaniaSek = 4.0;

        EfektWybuchu(double x, double y, String numerLotu) {
            this.x = x;
            this.y = y;
            this.numerLotu = numerLotu;
            this.wiekSek = 0.0;
        }
    }

    private static class PuffDymu {
        double x;
        double y;
        double vx;
        double vy;
        double wiekSek;
        final double maxWiek;
        final boolean ciemny;
        final double promienMax;

        PuffDymu(double x, double y, double vx, double vy, double maxWiek) {
            this(x, y, vx, vy, maxWiek, false, 14.0);
        }

        PuffDymu(double x, double y, double vx, double vy, double maxWiek, boolean ciemny, double promienMax) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.maxWiek = maxWiek;
            this.ciemny = ciemny;
            this.promienMax = promienMax;
            this.wiekSek = 0.0;
        }
    }

    private static class SpadajacySamolot {
        final String numerLotu;
        final KategoriaSamolotu kategoria;
        final double startX;
        final double startY;
        final double celX;
        final double celY;
        final boolean naPasie;
        double katRad;
        double wiekSek = 0.0;
        double timerDymu = 0.0;
        final double czasSpadaniaSek = 0.95;

        SpadajacySamolot(String numerLotu, KategoriaSamolotu kategoria, double startX, double startY,
                         double celX, double celY, double startKat, boolean naPasie) {
            this.numerLotu = numerLotu;
            this.kategoria = kategoria;
            this.startX = startX;
            this.startY = startY;
            this.celX = celX;
            this.celY = celY;
            this.katRad = startKat;
            this.naPasie = naPasie;
        }
    }

    private static class IskraWybuchu {
        double x;
        double y;
        double vx;
        double vy;
        double wiekSek = 0.0;
        final double maxWiek;
        final Color kolor;
        final int rozmiar;

        IskraWybuchu(double x, double y, double vx, double vy, double maxWiek, Color kolor, int rozmiar) {
            this.x = x;
            this.y = y;
            this.vx = vx;
            this.vy = vy;
            this.maxWiek = maxWiek;
            this.kolor = kolor;
            this.rozmiar = rozmiar;
        }
    }

    private static class WrakNaPasie {
        final double x;
        final double y;
        final String numerLotu;
        final boolean naPasie;
        double wiekSek = 0.0;
        double timerDymu = 0.0;
        double wygasanieSek = -1.0;

        WrakNaPasie(double x, double y, String numerLotu, boolean naPasie) {
            this.x = x;
            this.y = y;
            this.numerLotu = numerLotu;
            this.naPasie = naPasie;
        }
    }

    private static class CzastkaPogody {
        double u;
        double v;
        double predkosc;
        double dlugosc;
    }

    // =========================================================================
    // SZEROKI PANEL RADARU TMA 2D (60 FPS + ANIMACJE KATASTROF I POGODY)
    // =========================================================================
    private class PanelMapy2D extends JPanel {
        private final Map<String, StanWizualny> stany = new HashMap<>();
        private final List<OutroLot> outroLoty = new ArrayList<>();
        private final List<EfektWybuchu> wybuchy = new ArrayList<>();
        private final List<PuffDymu> dymyOpon = new ArrayList<>();
        private final Set<String> wyladowalyDym = new HashSet<>();
        private final List<CzastkaPogody> czastkiPogody = new ArrayList<>();
        private final List<SpadajacySamolot> spadajace = new ArrayList<>();
        private final List<IskraWybuchu> iskry = new ArrayList<>();
        private final List<WrakNaPasie> wraki = new ArrayList<>();
        private final Random randEfektow = new Random();

        private double katRadaruDeg = 0.0;
        private double blyskEkranu = 0.0;
        private double wstrzasSek = 0.0;
        private double czasDoBlyskawicy = 2.0;
        private double czasTrwaniaBlyskawicy = 0.0;
        private int blyskawicaX = 320;

        private int pasX = 480;
        private int pasY = 270;
        private int pasW = 340;
        private int pasH = 54;
        private int taxiY = 384;
        private int holdNCx = 220;
        private int holdNCy = 140;
        private int holdSCx = 220;
        private int holdSCy = 430;
        private int holdRx = 145;
        private int holdRy = 34;

        PanelMapy2D() {
            setBackground(BG_MAIN);
            setOpaque(true);
            setDoubleBuffered(true);

            for (int i = 0; i < 110; i++) {
                CzastkaPogody c = new CzastkaPogody();
                c.u = randEfektow.nextDouble();
                c.v = randEfektow.nextDouble();
                c.predkosc = 0.25 + randEfektow.nextDouble() * 0.45;
                c.dlugosc = 14 + randEfektow.nextDouble() * 24;
                czastkiPogody.add(c);
            }

            addMouseMotionListener(new MouseMotionAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    String trafiony = znajdzSamolotPodKursorem(e.getX(), e.getY());
                    if ((trafiony == null && wskazanyNumerLotu != null)
                            || (trafiony != null && !trafiony.equals(wskazanyNumerLotu))) {
                        wskazanyNumerLotu = trafiony;
                        setCursor(Cursor.getPredefinedCursor(
                                trafiony != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR
                        ));
                    }
                }
            });

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseExited(MouseEvent e) {
                    wskazanyNumerLotu = null;
                    setCursor(Cursor.getDefaultCursor());
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    String trafiony = znajdzSamolotPodKursorem(e.getX(), e.getY());
                    if (SwingUtilities.isRightMouseButton(e)) {
                        if (trafiony != null) {
                            wybierzLot(trafiony, true);
                            pokazMenuKontekstowe(trafiony, e.getX(), e.getY());
                        }
                    } else if (SwingUtilities.isLeftMouseButton(e)) {
                        wybierzLot(trafiony, trafiony != null);
                    }
                }
            });
        }

        private void przeliczGeometrie() {
            int w = Math.max(640, getWidth());
            int h = Math.max(420, getHeight());

            pasW = Math.max(250, Math.min(370, (int) (w * 0.37)));
            pasH = 52;
            int minPasX = Math.max(330, (int) (w * 0.48));
            int maxPasX = Math.max(minPasX, w - pasW - 95);
            pasX = Math.min(maxPasX, minPasX);
            pasY = (int) (h * 0.48) - pasH / 2;
            taxiY = pasY + pasH + 58;

            int szerokoscLewej = Math.max(250, pasX - 75);
            holdRx = Math.max(76, Math.min(165, (int) (szerokoscLewej * 0.43)));
            holdRy = Math.max(24, Math.min(36, (int) (h * 0.062)));
            holdNCx = 34 + holdRx + 16;
            holdNCy = Math.max(106, pasY - 78);
            holdSCx = holdNCx;
            holdSCy = Math.min(h - 78, pasY + pasH + 86);
        }

        void synchronizujZModelem(LotniskoEPKK lotnisko) {
            przeliczGeometrie();

            Set<String> obecne = new HashSet<>();
            for (Lot lot : lotnisko.getAktywneLoty()) {
                obecne.add(lot.getNumerLotu());
            }
            for (Lot lot : lotnisko.getKolejkaOdlotow()) {
                obecne.add(lot.getNumerLotu());
            }

            Map<String, Lot> zakonczoneMap = new HashMap<>();
            for (Lot l : lotnisko.getZakonczoneLoty()) {
                zakonczoneMap.put(l.getNumerLotu(), l);
            }
            Set<String> przekierowaneSet = new HashSet<>();
            for (Lot l : lotnisko.getPrzekierowaneLoty()) {
                przekierowaneSet.add(l.getNumerLotu());
            }
            Set<String> wypadkiSet = new HashSet<>();
            for (Lot l : lotnisko.getZdarzeniaAwaryjne()) {
                wypadkiSet.add(l.getNumerLotu());
            }

            var it = stany.entrySet().iterator();
            while (it.hasNext()) {
                Map.Entry<String, StanWizualny> entry = it.next();
                String nr = entry.getKey();
                if (!obecne.contains(nr)) {
                    StanWizualny sw = entry.getValue();
                    wyladowalyDym.remove(nr);
                    if (wypadkiSet.contains(nr)) {
                        if (sw.naPasie) {
                            wyzwolEksplozje(sw.renderX, sw.renderY, nr, true);
                        } else {
                            double celX = sw.renderX + 26.0;
                            double celY = Math.min(Math.max(120.0, getHeight() - 50.0), sw.renderY + 34.0);
                            spadajace.add(new SpadajacySamolot(
                                    nr, sw.lot.getSamolot().getProfil().getKategoria(),
                                    sw.renderX, sw.renderY, celX, celY, sw.renderKatRad, false
                            ));
                        }
                    } else if (przekierowaneSet.contains(nr)) {
                        outroLoty.add(new OutroLot(nr, sw.lot.getSamolot().getProfil().getKategoria(),
                                TypOutro.DIVERT_OUT, sw.renderX, sw.renderY, sw.renderKatRad, 2.4));
                    } else if (zakonczoneMap.containsKey(nr)) {
                        Lot zLot = zakonczoneMap.get(nr);
                        if (zLot.getKierunek() == RodzajOperacji.PRZYLOT) {
                            outroLoty.add(new OutroLot(nr, zLot.getSamolot().getProfil().getKategoria(),
                                    TypOutro.LANDED_ROLLOUT, sw.renderX, sw.renderY, sw.renderKatRad, 2.8));
                        } else {
                            outroLoty.add(new OutroLot(nr, zLot.getSamolot().getProfil().getKategoria(),
                                    TypOutro.TAKEOFF_CLIMB, sw.renderX, sw.renderY, sw.renderKatRad, 2.3));
                        }
                    }
                    it.remove();
                }
            }

            for (Lot lot : lotnisko.getAktywneLoty()) {
                rejestrujLubAktualizujStan(lot);
            }
            for (Lot lot : lotnisko.getKolejkaOdlotow()) {
                rejestrujLubAktualizujStan(lot);
            }

            wyznaczCelePozycji(lotnisko);
            for (StanWizualny sw : stany.values()) {
                if (sw.renderX == 0.0 && sw.renderY == 0.0) {
                    sw.renderX = sw.x;
                    sw.renderY = sw.y;
                    sw.renderKatRad = sw.katRad;
                }
            }
        }

        private void wyzwolEksplozje(double x, double y, String numerLotu, boolean naPasie) {
            wybuchy.add(new EfektWybuchu(x, y, numerLotu));
            wraki.add(new WrakNaPasie(x, y, numerLotu, naPasie));
            blyskEkranu = 0.92;
            wstrzasSek = 0.45;

            for (int i = 0; i < 30; i++) {
                double kat = randEfektow.nextDouble() * Math.PI * 2.0;
                double spd = 35.0 + randEfektow.nextDouble() * 145.0;
                Color kol = (i % 3 == 0) ? ACCENT_GOLD
                        : ((i % 3 == 1) ? new Color(249, 115, 22) : new Color(71, 85, 105));
                int rozm = (i % 4 == 0) ? 4 : 2;
                iskry.add(new IskraWybuchu(x, y, Math.cos(kat) * spd, Math.sin(kat) * spd,
                        0.6 + randEfektow.nextDouble() * 0.9, kol, rozm));
            }
        }

        private void rejestrujLubAktualizujStan(Lot lot) {
            StanWizualny sw = stany.computeIfAbsent(lot.getNumerLotu(), k -> {
                StanWizualny nowy = new StanWizualny();
                nowy.fazaOrbity = Math.abs(k.hashCode() % 628) / 100.0;
                return nowy;
            });
            sw.lot = lot;
            sw.promienTrafienia = obliczPromienTrafienia(lot.getSamolot().getProfil().getKategoria());
        }

        private double obliczPromienTrafienia(KategoriaSamolotu kat) {
            return switch (kat) {
                case MALY -> 23.0;
                case SREDNI -> 29.0;
                case DUZY -> 37.0;
            };
        }

        private double pobierzSlotKolejkiX(int indexOd0, int liczbaWKolejce) {
            int dostepnaSzer = Math.max(210, pasX - 58);
            double odstep = Math.min(92.0, dostepnaSzer / Math.max(3.6, liczbaWKolejce + 0.5));
            return Math.max(46.0, pasX - 52.0 - indexOd0 * odstep);
        }

        private void wyznaczCelePozycji(LotniskoEPKK lotnisko) {
            int cy = pasY + pasH / 2;
            Lot zajmujacy = lotnisko.getPasStartowy().getZajmujacyLot();

            List<Lot> przylotyKolejka = new ArrayList<>();
            List<Lot> przylotyHoldingN = new ArrayList<>();
            List<Lot> przylotyHoldingS = new ArrayList<>();

            int licznikHolding = 0;
            for (Lot lot : lotnisko.getAktywneLoty()) {
                if (lot == zajmujacy) {
                    continue;
                }
                int poz = silnik.pobierzPozycjeWKolejce(lot);
                if (poz > 0) {
                    przylotyKolejka.add(lot);
                } else if (lot.getStatus() == StatusLotu.ODEJSCIE_NA_DRUGI_KRAG) {
                    StanWizualny sw = stany.get(lot.getNumerLotu());
                    if (sw != null) {
                        sw.docelowyX = pasX + pasW * 0.42;
                        sw.docelowyY = Math.max(82.0, pasY - 58.0);
                        sw.docelowyKatRad = Math.PI;
                        sw.pozycjaKolejki = 0;
                        sw.naPasie = false;
                        sw.wHoldingu = false;
                        if (!sw.zainicjalizowany) {
                            sw.x = pasX + pasW * 0.65;
                            sw.y = cy;
                            sw.katRad = 0.0;
                            sw.zainicjalizowany = true;
                        }
                    }
                } else {
                    if (licznikHolding % 2 == 0) {
                        przylotyHoldingN.add(lot);
                    } else {
                        przylotyHoldingS.add(lot);
                    }
                    licznikHolding++;
                }
            }

            przylotyKolejka.sort((a, b) -> Integer.compare(
                    silnik.pobierzPozycjeWKolejce(a),
                    silnik.pobierzPozycjeWKolejce(b)
            ));

            for (int i = 0; i < przylotyKolejka.size(); i++) {
                Lot lot = przylotyKolejka.get(i);
                StanWizualny sw = stany.get(lot.getNumerLotu());
                if (sw == null) {
                    continue;
                }
                double tx = pobierzSlotKolejkiX(i, przylotyKolejka.size());
                sw.docelowyX = tx;
                sw.docelowyY = cy;
                sw.docelowyKatRad = 0.0;
                sw.pozycjaKolejki = silnik.pobierzPozycjeWKolejce(lot);
                sw.naPasie = false;
                sw.wHoldingu = false;
                if (!sw.zainicjalizowany) {
                    sw.x = Math.max(12.0, tx - 80.0);
                    sw.y = cy + (i % 2 == 0 ? -16 : 16);
                    sw.katRad = 0.0;
                    sw.wysokoscCienia = 10.0;
                    sw.zainicjalizowany = true;
                }
            }

            ustawHoldingGrupy(przylotyHoldingN, true);
            ustawHoldingGrupy(przylotyHoldingS, false);

            List<Lot> odlotyKolejka = new ArrayList<>();
            List<Lot> odlotyPlyta = new ArrayList<>();
            for (Lot lot : lotnisko.getKolejkaOdlotow()) {
                if (lot == zajmujacy) {
                    continue;
                }
                if (silnik.pobierzPozycjeWKolejce(lot) > 0) {
                    odlotyKolejka.add(lot);
                } else {
                    odlotyPlyta.add(lot);
                }
            }
            odlotyKolejka.sort((a, b) -> Integer.compare(
                    silnik.pobierzPozycjeWKolejce(a),
                    silnik.pobierzPozycjeWKolejce(b)
            ));

            for (int i = 0; i < odlotyKolejka.size(); i++) {
                Lot lot = odlotyKolejka.get(i);
                StanWizualny sw = stany.get(lot.getNumerLotu());
                if (sw == null) {
                    continue;
                }
                sw.docelowyX = pasX + 26.0 + Math.min(pasW - 60.0, i * 62.0);
                sw.docelowyY = taxiY;
                sw.docelowyKatRad = Math.PI;
                sw.pozycjaKolejki = silnik.pobierzPozycjeWKolejce(lot);
                sw.naPasie = false;
                sw.wHoldingu = false;
                if (!sw.zainicjalizowany) {
                    sw.x = pasX + pasW * 0.5;
                    sw.y = taxiY + 34.0;
                    sw.katRad = -Math.PI / 2.0;
                    sw.wysokoscCienia = 0.0;
                    sw.zainicjalizowany = true;
                }
            }

            for (int i = 0; i < odlotyPlyta.size(); i++) {
                Lot lot = odlotyPlyta.get(i);
                StanWizualny sw = stany.get(lot.getNumerLotu());
                if (sw == null) {
                    continue;
                }
                int col = i % 4;
                int row = i / 4;
                double standW = Math.max(58.0, (pasW - 56.0) / 3.0);
                sw.docelowyX = pasX + 28.0 + col * standW;
                sw.docelowyY = taxiY + 42.0 + row * 46.0;
                sw.docelowyKatRad = -Math.PI / 2.0;
                sw.pozycjaKolejki = 0;
                sw.naPasie = false;
                sw.wHoldingu = false;
                if (!sw.zainicjalizowany) {
                    sw.x = sw.docelowyX;
                    sw.y = sw.docelowyY + 8.0;
                    sw.katRad = sw.docelowyKatRad;
                    sw.wysokoscCienia = 0.0;
                    sw.zainicjalizowany = true;
                }
            }

            if (zajmujacy != null) {
                StanWizualny sw = stany.get(zajmujacy.getNumerLotu());
                if (sw != null) {
                    sw.naPasie = true;
                    sw.wHoldingu = false;
                    sw.pozycjaKolejki = 0;
                    sw.docelowyY = cy;
                    sw.docelowyKatRad = 0.0;
                    if (!sw.zainicjalizowany) {
                        sw.x = pasX - 10.0;
                        sw.y = cy;
                        sw.katRad = 0.0;
                        sw.zainicjalizowany = true;
                    }
                }
            }
        }

        private void ustawHoldingGrupy(List<Lot> grupa, boolean gora) {
            int n = Math.max(1, grupa.size());
            double cxH = gora ? holdNCx : holdSCx;
            double cyH = gora ? holdNCy : holdSCy;
            for (int i = 0; i < grupa.size(); i++) {
                Lot lot = grupa.get(i);
                StanWizualny sw = stany.get(lot.getNumerLotu());
                if (sw == null) {
                    continue;
                }
                sw.pozycjaKolejki = 0;
                sw.naPasie = false;
                sw.wHoldingu = true;
                sw.holdingGora = gora;
                double docelowaFaza = (2.0 * Math.PI * i) / n + (czasAnimacjiSek * (gora ? 0.50 : -0.50));
                sw.fazaOrbity = docelowaFaza;
                sw.docelowyX = cxH + Math.cos(docelowaFaza) * holdRx;
                sw.docelowyY = cyH + Math.sin(docelowaFaza) * holdRy;
                double dx = -Math.sin(docelowaFaza) * holdRx * (gora ? 1.0 : -1.0);
                double dy = Math.cos(docelowaFaza) * holdRy * (gora ? 1.0 : -1.0);
                sw.docelowyKatRad = Math.atan2(dy, dx);

                if (!sw.zainicjalizowany) {
                    sw.x = Math.max(14.0, cxH - holdRx - 30.0);
                    sw.y = cyH;
                    sw.katRad = 0.0;
                    sw.wysokoscCienia = 11.0;
                    sw.zainicjalizowany = true;
                }
            }
        }

        void aktualizujAnimacje(double dtSek, double postepTury) {
            przeliczGeometrie();
            wyznaczCelePozycji(silnik.getLotnisko());

            katRadaruDeg = (katRadaruDeg + dtSek * 72.0) % 360.0;
            if (blyskEkranu > 0.0) {
                blyskEkranu = Math.max(0.0, blyskEkranu - dtSek * 1.9);
            }
            if (wstrzasSek > 0.0) {
                wstrzasSek = Math.max(0.0, wstrzasSek - dtSek);
            }

            var itS = spadajace.iterator();
            while (itS.hasNext()) {
                SpadajacySamolot s = itS.next();
                s.wiekSek += dtSek;
                s.katRad += dtSek * 9.5;
                s.timerDymu += dtSek;
                double p = Math.min(1.0, s.wiekSek / s.czasSpadaniaSek);
                double curX = s.startX + (s.celX - s.startX) * p + Math.sin(p * 12.0) * 10.0 * (1.0 - p);
                double curY = s.startY + (s.celY - s.startY) * p;
                if (s.timerDymu >= 0.045) {
                    s.timerDymu = 0.0;
                    dymyOpon.add(new PuffDymu(curX, curY, (randEfektow.nextDouble() - 0.5) * 14.0,
                            -12.0 - randEfektow.nextDouble() * 12.0, 1.1, true, 16.0));
                }
                if (s.wiekSek >= s.czasSpadaniaSek) {
                    wyzwolEksplozje(s.celX, s.celY, s.numerLotu, s.naPasie);
                    itS.remove();
                }
            }

            var itI = iskry.iterator();
            while (itI.hasNext()) {
                IskraWybuchu isk = itI.next();
                isk.wiekSek += dtSek;
                isk.x += isk.vx * dtSek;
                isk.y += isk.vy * dtSek;
                isk.vx *= Math.exp(-dtSek * 2.8);
                isk.vy *= Math.exp(-dtSek * 2.8);
                if (isk.wiekSek >= isk.maxWiek) {
                    itI.remove();
                }
            }

            StatusPasa stPasa = silnik.getLotnisko().getPasStartowy().getStatus();
            boolean pasZablokowany = stPasa == StatusPasa.ZABLOKOWANY_FOD || stPasa == StatusPasa.ZAMKNIETY_WYPADEK;
            var itWr = wraki.iterator();
            while (itWr.hasNext()) {
                WrakNaPasie wr = itWr.next();
                wr.wiekSek += dtSek;
                if (wr.wygasanieSek < 0.0 && (!pasZablokowany && wr.wiekSek > 4.5)) {
                    wr.wygasanieSek = 0.0;
                }
                if (wr.wygasanieSek >= 0.0) {
                    wr.wygasanieSek += dtSek;
                    if (wr.wygasanieSek >= 1.5) {
                        itWr.remove();
                        continue;
                    }
                } else {
                    wr.timerDymu += dtSek;
                    if (wr.timerDymu >= 0.14) {
                        wr.timerDymu = 0.0;
                        dymyOpon.add(new PuffDymu(
                                wr.x + (randEfektow.nextDouble() - 0.5) * 10.0,
                                wr.y + (randEfektow.nextDouble() - 0.5) * 6.0,
                                8.0 + randEfektow.nextDouble() * 14.0,
                                -18.0 - randEfektow.nextDouble() * 16.0,
                                1.5, true, 20.0
                        ));
                    }
                }
            }

            ZdarzenieLosowe aktZ = silnik.getAktywneZdarzenie();
            String nazwaAktZ = (aktZ != null) ? aktZ.getNazwa().toLowerCase(Locale.ROOT) : "";
            if (nazwaAktZ.contains("burz") || nazwaAktZ.contains("szkwa")) {
                if (czasTrwaniaBlyskawicy > 0.0) {
                    czasTrwaniaBlyskawicy = Math.max(0.0, czasTrwaniaBlyskawicy - dtSek);
                } else {
                    czasDoBlyskawicy -= dtSek;
                    if (czasDoBlyskawicy <= 0.0) {
                        czasTrwaniaBlyskawicy = 0.22;
                        czasDoBlyskawicy = 2.0 + randEfektow.nextDouble() * 2.5;
                        blyskawicaX = 80 + randEfektow.nextInt(Math.max(120, getWidth() - 160));
                    }
                }
            } else {
                czasTrwaniaBlyskawicy = 0.0;
            }

            var itW = wybuchy.iterator();
            while (itW.hasNext()) {
                EfektWybuchu ef = itW.next();
                ef.wiekSek += dtSek;
                if (ef.wiekSek >= ef.czasTrwaniaSek) {
                    itW.remove();
                }
            }

            var itD = dymyOpon.iterator();
            while (itD.hasNext()) {
                PuffDymu d = itD.next();
                d.wiekSek += dtSek;
                d.x += d.vx * dtSek;
                d.y += d.vy * dtSek;
                if (d.wiekSek >= d.maxWiek) {
                    itD.remove();
                }
            }

            var itO = outroLoty.iterator();
            while (itO.hasNext()) {
                OutroLot o = itO.next();
                o.wiekSek += dtSek;
                if (o.wiekSek >= o.czasTrwaniaSek) {
                    itO.remove();
                }
            }

            if (aktZ != null && aktZ.getZagrozenie() == TypZagrozenia.OGRANICZENIE_RUCHU) {
                boolean burza = nazwaAktZ.contains("burz") || nazwaAktZ.contains("szkwa");
                double mnoznik = burza ? 1.55 : 1.0;
                for (CzastkaPogody c : czastkiPogody) {
                    c.u += dtSek * c.predkosc * 0.45 * mnoznik;
                    c.v += dtSek * c.predkosc * (burza ? 0.85 : 0.16);
                    if (c.u > 1.08) {
                        c.u = -0.06;
                        c.v = randEfektow.nextDouble();
                    }
                    if (c.v > 1.08) {
                        c.v = -0.06;
                        c.u = randEfektow.nextDouble();
                    }
                }
            }

            double faktor = 1.0 - Math.exp(-dtSek * 4.2);
            int cy = pasY + pasH / 2;

            for (StanWizualny sw : stany.values()) {
                if (sw.naPasie) {
                    double t = Math.max(0.0, Math.min(1.0, postepTury));
                    double targetX;
                    double targetAlt;
                    if (sw.lot.getStatus() == StatusLotu.LADOWANIE) {
                        if (t < 0.18) {
                            double u = t / 0.18;
                            targetX = (pasX - 40.0) + u * 66.0;
                            targetAlt = 6.0 * (1.0 - u);
                        } else {
                            double u = (t - 0.18) / 0.82;
                            double eased = 1.0 - Math.pow(1.0 - u, 1.75);
                            targetX = (pasX + 26.0) + eased * (pasW - 80.0);
                            targetAlt = 0.0;
                            if (wyladowalyDym.add(sw.lot.getNumerLotu())) {
                                wypuscDymPrzyziemienia(pasX + 28.0, cy);
                            }
                        }
                    } else {
                        if (t < 0.15) {
                            targetX = pasX + 18.0;
                            targetAlt = 0.0;
                        } else if (t < 0.72) {
                            double u = (t - 0.15) / 0.57;
                            targetX = pasX + 18.0 + (u * u) * (pasW - 70.0);
                            targetAlt = 0.0;
                        } else {
                            double u = (t - 0.72) / 0.28;
                            targetX = pasX + pasW - 52.0 + u * 110.0;
                            targetAlt = u * 12.0;
                        }
                    }

                    sw.x += (targetX - sw.x) * (1.0 - Math.exp(-dtSek * 8.0));
                    sw.y += (cy - sw.y) * (1.0 - Math.exp(-dtSek * 8.0));
                    sw.wysokoscCienia += (targetAlt - sw.wysokoscCienia) * (1.0 - Math.exp(-dtSek * 8.0));
                    sw.katRad = lerpKat(sw.katRad, 0.0, faktor);
                    sw.renderX = sw.x;
                    sw.renderY = sw.y;
                    sw.renderKatRad = sw.katRad;
                } else {
                    double targetAlt = (sw.lot.getKierunek() == RodzajOperacji.PRZYLOT)
                            ? (sw.pozycjaKolejki == 1 ? 6.5 : (sw.pozycjaKolejki > 1 ? 8.5 : 11.0))
                            : 0.0;
                    sw.x += (sw.docelowyX - sw.x) * faktor;
                    sw.y += (sw.docelowyY - sw.y) * faktor;
                    sw.wysokoscCienia += (targetAlt - sw.wysokoscCienia) * faktor;
                    sw.katRad = lerpKat(sw.katRad, sw.docelowyKatRad, faktor);
                    sw.renderX = sw.x;
                    sw.renderY = sw.y;
                    sw.renderKatRad = sw.katRad;
                }
            }
        }

        private void wypuscDymPrzyziemienia(double x, double y) {
            for (int i = 0; i < 6; i++) {
                double vx = -14.0 - randEfektow.nextDouble() * 20.0;
                double vy = (randEfektow.nextDouble() - 0.5) * 26.0;
                dymyOpon.add(new PuffDymu(x, y + (i % 2 == 0 ? -4 : 4), vx, vy, 0.8 + randEfektow.nextDouble() * 0.5));
            }
        }

        private double lerpKat(double aktualny, double docelowy, double t) {
            double diff = docelowy - aktualny;
            while (diff > Math.PI) {
                diff -= 2.0 * Math.PI;
            }
            while (diff < -Math.PI) {
                diff += 2.0 * Math.PI;
            }
            return aktualny + diff * t;
        }

        private String znajdzSamolotPodKursorem(int mx, int my) {
            String najlepszy = null;
            double minDist = Double.MAX_VALUE;
            for (StanWizualny sw : stany.values()) {
                double dx = mx - sw.renderX;
                double dy = my - sw.renderY;
                double dist = Math.hypot(dx, dy);
                boolean naEtykiecie = Math.abs(dx) <= 44 && dy >= 12 && dy <= 42;
                if (dist <= sw.promienTrafienia || naEtykiecie) {
                    if (dist < minDist) {
                        minDist = dist;
                        najlepszy = sw.lot.getNumerLotu();
                    }
                }
            }
            return najlepszy;
        }

        private void pokazMenuKontekstowe(String numerLotu, int mx, int my) {
            Lot lot = silnik.getLotnisko().znajdzLot(numerLotu);
            if (lot == null) {
                return;
            }
            boolean czyPrzylot = lot.getKierunek() == RodzajOperacji.PRZYLOT;
            boolean naPasie = lot.getStatus() == StatusLotu.LADOWANIE || lot.getStatus() == StatusLotu.START;
            int poz = silnik.pobierzPozycjeWKolejce(lot);

            JPopupMenu menu = new JPopupMenu();
            menu.setBackground(BG_PANEL);
            menu.setBorder(BorderFactory.createLineBorder(ACCENT_CYAN, 1));

            JMenuItem naglowek = new JMenuItem(lot.getNumerLotu() + " — " + lot.getSamolot().getModel()
                    + " [" + lot.getSamolot().getProfil().getKategoria() + "]");
            naglowek.setEnabled(false);
            naglowek.setFont(new Font("SansSerif", Font.BOLD, 12));
            menu.add(naglowek);

            if (czyPrzylot) {
                JMenuItem infoPaliwo = new JMenuItem(String.format(Locale.ROOT,
                        "Paliwo: %.0f kg | Opóźnienie: +%d min", lot.getPaliwoKg(), lot.getOpoznienieMin()));
                infoPaliwo.setEnabled(false);
                menu.add(infoPaliwo);
            }
            menu.addSeparator();

            if (!naPasie) {
                if (poz == 0) {
                    JMenuItem zgoda = new JMenuItem(czyPrzylot ? "✓ Dodaj do kolejki lądowania" : "✓ Dodaj do kolejki startu");
                    zgoda.addActionListener(ev -> silnik.dodajDoKolejkiZgod(numerLotu));
                    menu.add(zgoda);
                } else {
                    JMenuItem czekaj = new JMenuItem("Zdejmij z kolejki #" + poz + " (Czekaj)");
                    czekaj.addActionListener(ev -> silnik.usunZKolejkiZgod(numerLotu));
                    menu.add(czekaj);
                }
                if (czyPrzylot) {
                    JMenuItem divert = new JMenuItem("Przekieruj lot (Divert)");
                    divert.addActionListener(ev -> silnik.przekierujLot(numerLotu));
                    menu.add(divert);
                }
            } else {
                JMenuItem info = new JMenuItem("Operacja na pasie w toku...");
                info.setEnabled(false);
                menu.add(info);
            }
            menu.show(this, mx, my);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = pasX + pasW / 2;
            int cy = pasY + pasH / 2;

            AffineTransform przedWstrzasem = g2.getTransform();
            if (wstrzasSek > 0.01) {
                double sila = (wstrzasSek / 0.45) * 8.0;
                g2.translate((randEfektow.nextDouble() - 0.5) * 2.0 * sila,
                        (randEfektow.nextDouble() - 0.5) * 2.0 * sila);
            }

            LotniskoEPKK lotnisko = silnik.getLotnisko();
            PasStartowy pas = lotnisko.getPasStartowy();

            rysujTloRadaru(g2, w, h, cx, cy);
            rysujWiazkeRadaru(g2, cx, cy, Math.max(w, h));
            rysujStrefyHolding(g2);
            rysujInfrastruktureLotniska(g2, pas.getStatus(), pas.getZajmujacyLot());
            rysujRekawWiatrowy(g2);
            rysujFodNaPasie(g2, pas.getStatus(), cy);
            rysujWraki(g2);
            rysujSlotyKolejkiILS(g2, cy, lotnisko);
            rysujWektorZaznaczonegoLotu(g2, cy);
            rysujDymyOpon(g2);

            for (StanWizualny sw : stany.values()) {
                if (sw.lot.getSamolot().getProfil().getKategoria() == KategoriaSamolotu.DUZY && !sw.naPasie) {
                    rysujSladTurbulencji(g2, sw);
                }
            }

            rysujOutroLoty(g2, cy);

            StanWizualny naWierzchu = null;
            for (StanWizualny sw : stany.values()) {
                if (sw.lot.getNumerLotu().equals(wybranyNumerLotu)
                        || sw.lot.getNumerLotu().equals(wskazanyNumerLotu)) {
                    naWierzchu = sw;
                    continue;
                }
                rysujSamolot(g2, sw, false, false);
            }
            if (naWierzchu != null) {
                rysujSamolot(g2, naWierzchu,
                        naWierzchu.lot.getNumerLotu().equals(wybranyNumerLotu),
                        naWierzchu.lot.getNumerLotu().equals(wskazanyNumerLotu));
            }

            if ((pas.getStatus() == StatusPasa.ZABLOKOWANY_FOD || pas.getStatus() == StatusPasa.ZAMKNIETY_WYPADEK)
                    && silnik.isEkipaWTrakcie()) {
                rysujWozSluzbNaPasie(g2, cy);
            }

            rysujSpadajaceSamoloty(g2);
            rysujZagrozenieNaMapie(g2, w, h, cy);
            rysujEfektyWybuchow(g2);

            if (blyskEkranu > 0.01) {
                int alpha = Math.min(85, (int) (blyskEkranu * 85));
                g2.setColor(new Color(239, 68, 68, alpha));
                g2.fillRect(-12, -12, w + 24, h + 24);
            }

            g2.setTransform(przedWstrzasem);
            rysujLegende(g2, 14, h - 14);

            boolean czyPauza = silnik.isDzienZakonczony()
                    || silnik.czyWymagaDecyzjiZdarzenia()
                    || !autoSymulacjaAktywna
                    || INTERWALY_MS[indeksPredkosci] <= 0;
            if (czyPauza) {
                rysujBanerPauzy(g2, w, h);
            }

            g2.dispose();
        }

        private void rysujBanerPauzy(Graphics2D g2, int w, int h) {
            String etykieta;
            Color kolor;
            if (silnik.isDzienZakonczony()) {
                etykieta = "✓ KONIEC DNIA OPERACYJNEGO";
                kolor = ACCENT_GREEN;
            } else if (silnik.czyWymagaDecyzjiZdarzenia()) {
                etykieta = "|| PAUZA — WYMAGANA DECYZJA ATC";
                kolor = ACCENT_RED;
            } else if (zapauzowanoPrzezWybor) {
                etykieta = "|| PAUZA — PODGLĄD LOTU";
                kolor = ACCENT_GOLD;
            } else {
                etykieta = "|| SYMULACJA ZATRZYMANA";
                kolor = ACCENT_CYAN;
            }

            Stroke stara = g2.getStroke();
            g2.setColor(new Color(kolor.getRed(), kolor.getGreen(), kolor.getBlue(), 120));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRect(1, 1, w - 3, h - 3);
            g2.setStroke(stara);

            g2.setFont(new Font("Monospaced", Font.BOLD, 11));
            int tw = g2.getFontMetrics().stringWidth(etykieta) + 18;
            int bx = w - tw - 14;
            int by = 10;
            g2.setColor(new Color(12, 19, 34, 225));
            g2.fillRoundRect(bx, by, tw, 24, 6, 6);
            g2.setColor(kolor);
            g2.drawRoundRect(bx, by, tw, 24, 6, 6);
            g2.drawString(etykieta, bx + 9, by + 16);
        }

        private void rysujTloRadaru(Graphics2D g2, int w, int h, int cx, int cy) {
            g2.setColor(new Color(14, 23, 40));
            for (int x = 44; x < w; x += 44) {
                g2.drawLine(x, 0, x, h);
            }
            for (int y = 44; y < h; y += 44) {
                g2.drawLine(0, y, w, y);
            }

            g2.setColor(new Color(30, 64, 108, 95));
            int maxR = Math.max(w, h);
            for (int r = 110; r <= maxR; r += 120) {
                g2.drawOval(cx - r, cy - r, r * 2, r * 2);
            }

            g2.setFont(new Font("Monospaced", Font.BOLD, 12));
            g2.setColor(new Color(100, 116, 139));
            g2.drawString("RADAR TMA KRAKÓW • EPKK (60 FPS | 07/25)", 14, 22);
        }

        private void rysujWiazkeRadaru(Graphics2D g2, int cx, int cy, int r) {
            for (int i = 0; i < 18; i++) {
                double kat = katRadaruDeg + i * 1.4;
                int alpha = (int) ((1.0 - (i / 18.0)) * 20);
                g2.setColor(new Color(56, 189, 248, alpha));
                g2.fillArc(cx - r, cy - r, r * 2, r * 2, (int) Math.round(kat), 2);
            }
            double rad = Math.toRadians(-katRadaruDeg);
            g2.setColor(new Color(56, 189, 248, 75));
            g2.drawLine(cx, cy, cx + (int) (Math.cos(rad) * r), cy + (int) (Math.sin(rad) * r));
        }

        private void rysujStrefyHolding(Graphics2D g2) {
            Stroke stara = g2.getStroke();
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f, new float[]{6, 6}, 0));
            g2.setColor(new Color(56, 189, 248, 75));

            g2.drawOval(holdNCx - holdRx, holdNCy - holdRy, holdRx * 2, holdRy * 2);
            g2.drawOval(holdSCx - holdRx, holdSCy - holdRy, holdRx * 2, holdRy * 2);

            g2.setStroke(stara);
            g2.setFont(new Font("Monospaced", Font.BOLD, 10));
            g2.setColor(new Color(125, 211, 252, 130));
            g2.drawString("HOLDING N  ↻", holdNCx - 36, holdNCy - holdRy - 6);
            g2.drawString("HOLDING S  ↺", holdSCx - 36, holdSCy + holdRy + 14);
        }

        private void rysujSlotyKolejkiILS(Graphics2D g2, int cy, LotniskoEPKK lotnisko) {
            Lot zajmujacy = lotnisko.getPasStartowy().getZajmujacyLot();
            int ileWKolejce = 0;
            for (Lot lot : lotnisko.getAktywneLoty()) {
                if (lot != zajmujacy && silnik.pobierzPozycjeWKolejce(lot) > 0) {
                    ileWKolejce++;
                }
            }
            int rysujSlotow = Math.max(3, Math.min(5, ileWKolejce));

            g2.setFont(new Font("Monospaced", Font.BOLD, 10));
            for (int i = 0; i < rysujSlotow; i++) {
                int sx = (int) Math.round(pobierzSlotKolejkiX(i, rysujSlotow));
                boolean zajetySlot = i < ileWKolejce;
                g2.setColor(zajetySlot ? new Color(56, 189, 248, 125) : new Color(56, 189, 248, 45));
                g2.drawOval(sx - 12, cy - 12, 24, 24);
                g2.drawString("#" + (i + 1), sx - 6, cy + 25);
            }
        }

        private void rysujInfrastruktureLotniska(Graphics2D g2, StatusPasa status, Lot zajmujacy) {
            int cy = pasY + pasH / 2;
            Stroke stara = g2.getStroke();

            g2.setColor(new Color(56, 189, 248, 22));
            g2.fillRect(16, cy - 22, Math.max(10, pasX - 20), 44);

            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f, new float[]{8, 8}, 0));
            g2.setColor(new Color(56, 189, 248, 150));
            g2.drawLine(16, cy, pasX - 6, cy);
            g2.setColor(new Color(167, 139, 250, 140));
            g2.drawLine(pasX + pasW + 6, cy, getWidth() - 12, cy);
            g2.setStroke(stara);

            if (zajmujacy != null && zajmujacy.getStatus() == StatusLotu.LADOWANIE) {
                int rabbit = (int) ((czasAnimacjiSek * 12.0) % 6.0);
                for (int i = 0; i < 6; i++) {
                    int lx = pasX - 18 - (5 - i) * 18;
                    boolean swieci = (i == rabbit);
                    g2.setColor(swieci ? new Color(255, 255, 255, 235) : new Color(56, 189, 248, 70));
                    g2.fillOval(lx - 3, cy - 3, 6, 6);
                }
            }

            g2.setFont(new Font("Monospaced", Font.BOLD, 11));
            g2.setColor(ACCENT_CYAN);
            g2.drawString("ILS 07 ►", 18, cy - 26);
            g2.setColor(ACCENT_VIOLET);
            g2.drawString("SID 25 ►", getWidth() - 74, cy - 12);

            g2.setColor(new Color(30, 41, 59));
            g2.setStroke(new BasicStroke(16f));
            g2.drawLine(pasX + 18, taxiY, pasX + pasW - 18, taxiY);
            g2.drawLine(pasX + 20, pasY + pasH, pasX + 20, taxiY);
            g2.drawLine(pasX + pasW / 2, pasY + pasH, pasX + pasW / 2, taxiY);
            g2.drawLine(pasX + pasW - 20, pasY + pasH, pasX + pasW - 20, taxiY);

            g2.setColor(new Color(234, 179, 8, 165));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(pasX + 18, taxiY, pasX + pasW - 18, taxiY);
            g2.drawLine(pasX + 20, pasY + pasH, pasX + 20, taxiY);
            g2.drawLine(pasX + pasW - 20, pasY + pasH, pasX + pasW - 20, taxiY);
            g2.setStroke(stara);

            g2.setColor(ACCENT_RED);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawLine(pasX + 10, pasY + pasH + 8, pasX + 30, pasY + pasH + 8);
            g2.setStroke(stara);

            int standY = taxiY + 26;
            double standStep = Math.max(58.0, (pasW - 56.0) / 3.0);
            g2.setFont(new Font("Monospaced", Font.PLAIN, 9));
            for (int i = 0; i < 4; i++) {
                int sx = (int) Math.round(pasX + 28.0 + i * standStep);
                g2.setColor(new Color(23, 35, 52));
                g2.fillRoundRect(sx - 20, standY, 40, 32, 4, 4);
                g2.setColor(new Color(71, 85, 105));
                g2.drawRoundRect(sx - 20, standY, 40, 32, 4, 4);
                g2.setColor(TEXT_MUTED);
                g2.drawString("P" + (i + 1), sx - 6, standY + 28);
            }

            int termW = Math.min(220, pasW - 10);
            int termH = 26;
            int termX = pasX + (pasW - termW) / 2;
            int termY = standY + 38;
            g2.setColor(new Color(25, 36, 54));
            g2.fillRoundRect(termX, termY, termW, termH, 6, 6);
            g2.setColor(BORDER_COLOR);
            g2.drawRoundRect(termX, termY, termW, termH, 6, 6);
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2.drawString("TERMINAL EPKK", termX + (termW / 2) - 42, termY + 17);

            g2.setColor(new Color(38, 49, 68));
            g2.fillRoundRect(pasX, pasY, pasW, pasH, 6, 6);

            Color kolorStatusu = switch (status) {
                case WOLNY -> ACCENT_GREEN;
                case ZAJETY -> ACCENT_AMBER;
                case ZABLOKOWANY_FOD, ZAMKNIETY_WYPADEK -> ACCENT_RED;
            };
            g2.setColor(kolorStatusu);
            g2.setStroke(new BasicStroke(2.5f));
            g2.drawRoundRect(pasX, pasY, pasW, pasH, 6, 6);
            g2.setStroke(stara);

            boolean puls = Math.sin(czasAnimacjiSek * 8.0) > 0;
            Color kolorLamp = (status == StatusPasa.ZABLOKOWANY_FOD || status == StatusPasa.ZAMKNIETY_WYPADEK)
                    ? (puls ? ACCENT_RED : new Color(120, 20, 20))
                    : (status == StatusPasa.WOLNY ? new Color(134, 239, 172, 200) : ACCENT_AMBER);
            g2.setColor(kolorLamp);
            for (int lx = pasX + 12; lx <= pasX + pasW - 12; lx += 34) {
                g2.fillOval(lx - 2, pasY - 5, 4, 4);
                g2.fillOval(lx - 2, pasY + pasH + 1, 4, 4);
            }

            g2.setColor(new Color(226, 232, 240, 195));
            for (int dy = 7; dy <= pasH - 11; dy += 8) {
                g2.fillRect(pasX + 8, pasY + dy, 16, 4);
                g2.fillRect(pasX + pasW - 24, pasY + dy, 16, 4);
            }
            Color liniaSrodka = (zajmujacy != null && zajmujacy.getStatus() == StatusLotu.START)
                    ? ACCENT_GREEN
                    : new Color(226, 232, 240, 195);
            g2.setColor(liniaSrodka);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f, new float[]{14, 12}, 0));
            g2.drawLine(pasX + 54, cy, pasX + pasW - 54, cy);
            g2.setStroke(stara);

            g2.setColor(new Color(226, 232, 240, 220));
            g2.setFont(new Font("Monospaced", Font.BOLD, 14));
            g2.drawString("07", pasX + 30, cy + 5);
            g2.drawString("25", pasX + pasW - 48, cy + 5);

            if (status == StatusPasa.ZABLOKOWANY_FOD || status == StatusPasa.ZAMKNIETY_WYPADEK) {
                Graphics2D gc = (Graphics2D) g2.create();
                gc.setClip(pasX + 2, pasY + 2, pasW - 4, pasH - 4);
                gc.setColor(new Color(239, 68, 68, 52));
                gc.fillRect(pasX, pasY, pasW, pasH);

                gc.setColor(new Color(239, 68, 68, 70));
                int offset = (int) ((czasAnimacjiSek * 28.0) % 28.0);
                gc.setStroke(new BasicStroke(6f));
                for (int sx = pasX - 40 + offset; sx < pasX + pasW + 40; sx += 28) {
                    gc.drawLine(sx, pasY, sx - 28, pasY + pasH);
                }
                gc.dispose();

                String etykieta = (silnik.getNazwaAktywnejEkipy() != null ? silnik.getNazwaAktywnejEkipy() : status.name())
                        + " (" + silnik.getPozostaleTuryBlokady() + " tur)";
                g2.setFont(new Font("SansSerif", Font.BOLD, 11));
                int tw = g2.getFontMetrics().stringWidth(etykieta) + 16;
                int bx = pasX + (pasW - tw) / 2;
                g2.setColor(new Color(127, 29, 29, 235));
                g2.fillRoundRect(bx, cy - 11, tw, 22, 6, 6);
                g2.setColor(new Color(254, 226, 226));
                g2.drawString(etykieta, bx + 8, cy + 4);
            }
        }

        private void rysujRekawWiatrowy(Graphics2D g2) {
            int wx = pasX + 26;
            int wy = pasY - 22;
            ZdarzenieLosowe z = silnik.getAktywneZdarzenie();
            String nazwa = (z != null) ? z.getNazwa().toLowerCase(Locale.ROOT) : "";
            boolean mocnyWiatr = nazwa.contains("wiatr") || nazwa.contains("burz") || nazwa.contains("szkwa");

            g2.setColor(TEXT_MUTED);
            g2.setStroke(new BasicStroke(2f));
            g2.drawLine(wx, wy + 8, wx, wy - 6);

            double dlugosc = mocnyWiatr ? 24.0 : 12.0;
            double wychylenieY = mocnyWiatr
                    ? (3.0 + Math.sin(czasAnimacjiSek * 18.0) * 4.0)
                    : (7.0 + Math.sin(czasAnimacjiSek * 3.0) * 1.5);

            Polygon rekaw = new Polygon(
                    new int[]{wx, wx + (int) dlugosc, wx + (int) dlugosc, wx},
                    new int[]{wy - 6, wy - 5 + (int) wychylenieY, wy + (int) wychylenieY, wy - 1},
                    4
            );
            g2.setColor(mocnyWiatr ? ACCENT_RED : ACCENT_AMBER);
            g2.fillPolygon(rekaw);
            g2.setColor(Color.WHITE);
            g2.fillRect(wx + (int) (dlugosc * 0.35), wy - 4 + (int) (wychylenieY * 0.35), 4, 4);

            if (mocnyWiatr) {
                g2.setFont(new Font("Monospaced", Font.BOLD, 9));
                g2.setColor(ACCENT_AMBER);
                g2.drawString(nazwa.contains("burz") ? "GUST 38kt" : "WIND 28kt", wx + 28, wy);
            }
        }

        private void rysujFodNaPasie(Graphics2D g2, StatusPasa status, int cy) {
            if (status != StatusPasa.ZABLOKOWANY_FOD || !wraki.isEmpty()) {
                return;
            }
            int[] dx = {70, 118, 154, 195, 224};
            int[] dy = {-10, 8, -5, 11, -8};
            for (int i = 0; i < dx.length; i++) {
                int fx = pasX + Math.min(pasW - 45, dx[i]);
                int fy = cy + dy[i];
                g2.setColor(new Color(15, 23, 42));
                g2.fillRect(fx - 4, fy - 2, 8, 4);
                g2.setColor(ACCENT_GOLD);
                g2.drawRect(fx - 4, fy - 2, 8, 4);
            }
        }

        private void rysujSpadajaceSamoloty(Graphics2D g2) {
            for (SpadajacySamolot s : spadajace) {
                double p = Math.min(1.0, s.wiekSek / s.czasSpadaniaSek);
                double curX = s.startX + (s.celX - s.startX) * p + Math.sin(p * 12.0) * 10.0 * (1.0 - p);
                double curY = s.startY + (s.celY - s.startY) * p;
                double skala = Math.max(0.45, 1.0 - p * 0.45);

                AffineTransform stary = g2.getTransform();
                g2.translate(curX, curY);
                g2.rotate(s.katRad);
                g2.scale(skala, skala);
                rysujSylwetkeWedlugKategorii(g2, s.kategoria, ACCENT_RED);
                g2.setTransform(stary);

                g2.setFont(new Font("Monospaced", Font.BOLD, 10));
                g2.setColor(ACCENT_RED);
                g2.drawString("MAYDAY " + s.numerLotu, (int) curX - 30, (int) curY - 14);
            }
        }

        private void rysujWraki(Graphics2D g2) {
            for (WrakNaPasie wr : wraki) {
                float alfa = (wr.wygasanieSek >= 0.0)
                        ? (float) Math.max(0.0, 1.0 - wr.wygasanieSek / 1.5)
                        : 1.0f;
                Graphics2D gw = (Graphics2D) g2.create();
                gw.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alfa));

                int x = (int) wr.x;
                int y = (int) wr.y;
                gw.setColor(new Color(15, 23, 42, 220));
                gw.fillOval(x - 18, y - 11, 36, 22);

                double puls = Math.sin(czasAnimacjiSek * 17.0 + x) * 3.0;
                int rZew = (int) (11 + puls);
                int rWew = (int) (6 + puls * 0.5);
                gw.setColor(new Color(239, 68, 68, 200));
                gw.fillOval(x - rZew, y - rZew, rZew * 2, rZew * 2);
                gw.setColor(new Color(250, 204, 21, 225));
                gw.fillOval(x - rWew, y - rWew, rWew * 2, rWew * 2);
                gw.dispose();
            }
        }

        private void rysujDymyOpon(Graphics2D g2) {
            for (PuffDymu d : dymyOpon) {
                double p = Math.min(1.0, d.wiekSek / d.maxWiek);
                int r = (int) (4 + p * d.promienMax);
                int alpha = Math.max(0, (int) ((1.0 - p) * (d.ciemny ? 165 : 145)));
                g2.setColor(d.ciemny ? new Color(30, 41, 59, alpha) : new Color(226, 232, 240, alpha));
                g2.fillOval((int) d.x - r, (int) d.y - r, r * 2, r * 2);
            }
        }

        private void rysujOutroLoty(Graphics2D g2, int cy) {
            for (OutroLot o : outroLoty) {
                double p = Math.min(1.0, o.wiekSek / o.czasTrwaniaSek);
                double x = o.startX;
                double y = o.startY;
                double kat = o.startKat;
                double alt = 0.0;
                float alpha = 1.0f;
                Color kolor = ACCENT_GREEN;
                String suffix = "";

                if (o.typ == TypOutro.LANDED_ROLLOUT) {
                    int exitX = pasX + pasW - 20;
                    int parkX = pasX + pasW / 2;
                    int parkY = taxiY + 30;
                    if (p < 0.35) {
                        double u = p / 0.35;
                        x = o.startX + (exitX - o.startX) * u;
                        y = o.startY + (cy - o.startY) * u;
                        kat = 0.0;
                    } else if (p < 0.60) {
                        double u = (p - 0.35) / 0.25;
                        x = exitX;
                        y = cy + (taxiY - cy) * u;
                        kat = Math.PI / 2.0;
                    } else {
                        double u = (p - 0.60) / 0.40;
                        x = exitX + (parkX - exitX) * u;
                        y = taxiY + (parkY - taxiY) * Math.max(0.0, (u - 0.5) * 2.0);
                        kat = Math.PI;
                    }
                    alpha = (p > 0.72) ? (float) ((1.0 - p) / 0.28) : 1.0f;
                    kolor = ACCENT_GREEN;
                    suffix = " PARK";
                } else if (o.typ == TypOutro.TAKEOFF_CLIMB) {
                    x = o.startX + p * (getWidth() - o.startX + 60);
                    y = o.startY - p * 30.0;
                    kat = -0.06;
                    alt = 10.0 + p * 14.0;
                    alpha = (float) Math.max(0.0, 1.0 - p * 0.85);
                    kolor = ACCENT_VIOLET;
                    suffix = " CLIMB";
                } else {
                    x = o.startX - p * 180.0;
                    y = o.startY - p * 90.0;
                    kat = Math.toRadians(-155);
                    alt = 12.0;
                    alpha = (float) Math.max(0.0, 1.0 - p);
                    kolor = ACCENT_AMBER;
                    suffix = " DIVERT";
                }

                Graphics2D gOut = (Graphics2D) g2.create();
                Composite c = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.0f, Math.min(1.0f, alpha)));
                gOut.setComposite(c);

                if (alt > 0.5) {
                    AffineTransform sTr = gOut.getTransform();
                    gOut.translate(x + alt, y + alt);
                    gOut.rotate(kat);
                    rysujSylwetkeWedlugKategorii(gOut, o.kategoria, new Color(0, 0, 0, 95));
                    gOut.setTransform(sTr);
                }

                AffineTransform tr = gOut.getTransform();
                gOut.translate(x, y);
                gOut.rotate(kat);
                rysujSylwetkeWedlugKategorii(gOut, o.kategoria, kolor);
                gOut.setTransform(tr);

                gOut.setFont(new Font("Monospaced", Font.BOLD, 10));
                gOut.setColor(kolor);
                gOut.drawString(o.numerLotu + suffix, (int) x - 24, (int) y + 20);
                gOut.dispose();
            }
        }

        private void rysujWozSluzbNaPasie(Graphics2D g2, int cy) {
            boolean trybRatowniczy = silnik.getLotnisko().getPasStartowy().getStatus() == StatusPasa.ZAMKNIETY_WYPADEK
                    || !wraki.isEmpty()
                    || (silnik.getNazwaAktywnejEkipy() != null
                    && silnik.getNazwaAktywnejEkipy().toLowerCase(Locale.ROOT).contains("ratownicz"));

            if (trybRatowniczy) {
                double celX = !wraki.isEmpty() ? wraki.get(0).x : (pasX + pasW * 0.45);
                double celY = !wraki.isEmpty() ? wraki.get(0).y : cy;

                int w1x = (int) (celX - 36 + Math.sin(czasAnimacjiSek * 2.0) * 3.0);
                int w2x = (int) (celX + 36 - Math.sin(czasAnimacjiSek * 2.0) * 3.0);
                int wy = (int) celY + 12;

                rysujPojazdSluzb(g2, w1x, wy, true);
                rysujPojazdSluzb(g2, w2x, wy, true);

                Stroke stara = g2.getStroke();
                float fazaPiany = (float) (10.0 - ((czasAnimacjiSek * 40.0) % 10.0));
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                        new float[]{5, 5}, fazaPiany));
                g2.setColor(new Color(224, 242, 254, 200));
                g2.drawLine(w1x + 6, wy - 2, (int) celX - 3, (int) celY);
                g2.drawLine(w2x - 6, wy - 2, (int) celX + 3, (int) celY);
                g2.setStroke(stara);
            } else {
                double faza = (Math.sin(czasAnimacjiSek * 1.6) + 1.0) / 2.0;
                int vx = pasX + 28 + (int) (faza * (pasW - 56));
                rysujPojazdSluzb(g2, vx, cy + 14, false);
            }
        }

        private void rysujPojazdSluzb(Graphics2D g2, int vx, int vy, boolean straz) {
            Color beacon = straz
                    ? ((Math.sin(czasAnimacjiSek * 16.0 + vx) > 0) ? new Color(59, 130, 246) : ACCENT_RED)
                    : ACCENT_GOLD;
            int alpha = (int) (110 + 95 * Math.abs(Math.sin(czasAnimacjiSek * 12.0)));
            g2.setColor(new Color(beacon.getRed(), beacon.getGreen(), beacon.getBlue(), alpha));
            g2.fillOval(vx - 11, vy - 11, 22, 22);

            g2.setColor(straz ? new Color(220, 38, 38) : new Color(248, 250, 252));
            g2.fillRoundRect(vx - 8, vy - 4, 16, 8, 3, 3);
            g2.setColor(beacon);
            g2.fillOval(vx - 2, vy - 2, 4, 4);
        }

        private void rysujWektorZaznaczonegoLotu(Graphics2D g2, int cy) {
            if (wybranyNumerLotu == null) {
                return;
            }
            StanWizualny sw = stany.get(wybranyNumerLotu);
            if (sw == null || sw.naPasie) {
                return;
            }
            boolean czyPrzylot = sw.lot.getKierunek() == RodzajOperacji.PRZYLOT;
            double celX = czyPrzylot ? pasX : (pasX + 18);
            double celY = czyPrzylot ? cy : taxiY;

            Stroke stara = g2.getStroke();
            float fazaWektora = (float) (13.0 - ((czasAnimacjiSek * 30.0) % 13.0));
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f,
                    new float[]{7, 6}, fazaWektora));
            g2.setColor(new Color(250, 204, 21, 185));
            g2.drawLine((int) sw.renderX, (int) sw.renderY, (int) celX, (int) celY);
            g2.setStroke(stara);
        }

        private void rysujSladTurbulencji(Graphics2D g2, StanWizualny sw) {
            AffineTransform stary = g2.getTransform();
            g2.translate(sw.renderX, sw.renderY);
            g2.rotate(sw.renderKatRad);

            Stroke stara = g2.getStroke();
            g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 10f, new float[]{4, 5}, 0));
            g2.setColor(new Color(148, 163, 184, 70));
            g2.drawLine(-24, -7, -60, -17);
            g2.drawLine(-24, 7, -60, 17);
            g2.setStroke(stara);
            g2.setTransform(stary);
        }

        private void rysujSamolot(Graphics2D g2, StanWizualny sw, boolean wybrany, boolean hover) {
            Lot lot = sw.lot;
            KategoriaSamolotu kat = lot.getSamolot().getProfil().getKategoria();
            int x = (int) Math.round(sw.renderX);
            int y = (int) Math.round(sw.renderY);

            boolean krytycznePaliwo = lot.getKierunek() == RodzajOperacji.PRZYLOT
                    && lot.czyWymagaDivertu(lot.getSamolot().getProfil());
            Color kolor = sw.naPasie
                    ? ACCENT_GREEN
                    : (lot.getKierunek() == RodzajOperacji.ODLOT ? ACCENT_VIOLET : wyznaczKolorSamolotuPrzylotu(lot));

            if (krytycznePaliwo) {
                double puls = (Math.sin(czasAnimacjiSek * 8.0) + 1.0) / 2.0;
                int r = (int) (sw.promienTrafienia + 2 + puls * 9);
                g2.setColor(new Color(239, 68, 68, (int) (55 + puls * 95)));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(x - r, y - r, r * 2, r * 2);
                g2.setColor(new Color(239, 68, 68, 40));
                g2.fillOval(x - r + 4, y - r + 4, (r - 4) * 2, (r - 4) * 2);
            } else if (sw.naPasie) {
                int r = (int) (sw.promienTrafienia + 4);
                g2.setColor(new Color(34, 197, 94, 50));
                g2.fillOval(x - r, y - r, r * 2, r * 2);
            }

            if (wybrany || hover) {
                int r = (int) (sw.promienTrafienia + 5);
                Stroke stara = g2.getStroke();
                float fazaCel = (float) ((czasAnimacjiSek * 20.0) % 10.0);
                g2.setStroke(new BasicStroke(wybrany ? 2f : 1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL,
                        10f, new float[]{6, 4}, fazaCel));
                g2.setColor(wybrany ? ACCENT_GOLD : new Color(241, 245, 249, 175));
                g2.drawOval(x - r, y - r, r * 2, r * 2);
                g2.setStroke(stara);
            }

            if (sw.wysokoscCienia > 0.4) {
                AffineTransform sTr = g2.getTransform();
                g2.translate(sw.renderX + sw.wysokoscCienia, sw.renderY + sw.wysokoscCienia);
                g2.rotate(sw.renderKatRad);
                rysujSylwetkeWedlugKategorii(g2, kat, new Color(0, 0, 0, 88));
                g2.setTransform(sTr);
            }

            AffineTransform stary = g2.getTransform();
            g2.translate(sw.renderX, sw.renderY);
            g2.rotate(sw.renderKatRad);
            rysujSylwetkeWedlugKategorii(g2, kat, kolor);
            g2.setTransform(stary);

            String katLitera = (kat == KategoriaSamolotu.MALY) ? "M" : (kat == KategoriaSamolotu.DUZY ? "D" : "S");
            String tag = lot.getNumerLotu() + " [" + katLitera + "]";
            if (sw.pozycjaKolejki > 0) {
                tag += " #" + sw.pozycjaKolejki;
            }
            if (krytycznePaliwo) {
                tag += " !";
            }

            g2.setFont(new Font("Monospaced", Font.BOLD, 10));
            FontMetrics fm = g2.getFontMetrics();
            int tw = fm.stringWidth(tag) + 10;
            int tx = x - tw / 2;
            int ty = y + (kat == KategoriaSamolotu.DUZY ? 26 : (kat == KategoriaSamolotu.SREDNI ? 20 : 15));

            g2.setColor(new Color(12, 19, 34, 232));
            g2.fillRoundRect(tx, ty, tw, 16, 5, 5);
            g2.setColor(wybrany ? ACCENT_GOLD : (krytycznePaliwo ? ACCENT_RED : kolor));
            g2.drawRoundRect(tx, ty, tw, 16, 5, 5);
            g2.setColor(krytycznePaliwo ? new Color(254, 202, 202) : TEXT_PRIMARY);
            g2.drawString(tag, tx + 5, ty + 12);

            if (hover) {
                String info = lot.getSamolot().getModel()
                        + (lot.getKierunek() == RodzajOperacji.PRZYLOT
                        ? String.format(Locale.ROOT, " | %.0f kg", lot.getPaliwoKg())
                        : " | ODLOT")
                        + (lot.getOpoznienieMin() > 0 ? " | +" + lot.getOpoznienieMin() + "m" : "");
                g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
                int iw = g2.getFontMetrics().stringWidth(info) + 12;
                int ix = Math.max(8, Math.min(getWidth() - iw - 8, x - iw / 2));
                int iy = ty + 19;
                g2.setColor(new Color(15, 23, 42, 240));
                g2.fillRoundRect(ix, iy, iw, 18, 5, 5);
                g2.setColor(BORDER_COLOR);
                g2.drawRoundRect(ix, iy, iw, 18, 5, 5);
                g2.setColor(TEXT_PRIMARY);
                g2.drawString(info, ix + 6, iy + 13);
            }
        }

        private void rysujSylwetkeWedlugKategorii(Graphics2D g2, KategoriaSamolotu kat, Color kolor) {
            boolean cien = (kolor.getAlpha() < 150);
            if (kat == KategoriaSamolotu.MALY) {
                Polygon kadlub = new Polygon(
                        new int[]{11, 6, -4, -11, -11, -4, 6},
                        new int[]{0, 2, 2, 1, -1, -2, -2},
                        7
                );
                g2.setColor(kolor);
                g2.fillRect(-1, -13, 5, 26);
                g2.fillRect(-11, -5, 3, 10);
                g2.fillPolygon(kadlub);
                if (!cien) {
                    g2.setColor(BG_MAIN);
                    g2.drawPolygon(kadlub);
                    int smiglo = (int) (4 + 2 * Math.sin(czasAnimacjiSek * 45.0));
                    g2.setColor(new Color(226, 232, 240, 190));
                    g2.drawLine(12, -smiglo, 12, smiglo);
                }
            } else if (kat == KategoriaSamolotu.DUZY) {
                Polygon skrzydla = new Polygon(
                        new int[]{7, -8, -12, -5, -5, -12, -8, 7},
                        new int[]{4, 27, 27, 4, -4, -27, -27, -4},
                        8
                );
                Polygon ogon = new Polygon(
                        new int[]{-19, -24, -26, -22, -22, -26, -24, -19},
                        new int[]{2, 12, 12, 2, -2, -12, -12, -2},
                        8
                );
                Polygon kadlub = new Polygon(
                        new int[]{25, 19, 8, -15, -24, -25, -24, -15, 8, 19},
                        new int[]{0, 4, 4, 4, 2, 0, -2, -4, -4, -4},
                        10
                );
                if (!cien) {
                    g2.setColor(kolor.darker());
                    g2.fillRoundRect(1, 9, 8, 5, 3, 3);
                    g2.fillRoundRect(1, -14, 8, 5, 3, 3);
                }
                g2.setColor(kolor);
                g2.fillPolygon(skrzydla);
                g2.fillPolygon(ogon);
                g2.fillPolygon(kadlub);
                if (!cien) {
                    g2.setColor(BG_MAIN);
                    g2.drawPolygon(skrzydla);
                    g2.drawPolygon(kadlub);
                }
            } else {
                Polygon skrzydla = new Polygon(
                        new int[]{5, -5, -8, -3, -3, -8, -5, 5},
                        new int[]{3, 18, 18, 3, -3, -18, -18, -3},
                        8
                );
                Polygon ogon = new Polygon(
                        new int[]{-13, -17, -18, -15, -15, -18, -17, -13},
                        new int[]{1, 8, 8, 1, -1, -8, -8, -1},
                        8
                );
                Polygon kadlub = new Polygon(
                        new int[]{17, 12, -10, -16, -17, -16, -10, 12},
                        new int[]{0, 3, 3, 1, 0, -1, -3, -3},
                        8
                );
                if (!cien) {
                    g2.setColor(kolor.darker());
                    g2.fillRoundRect(0, 6, 6, 4, 2, 2);
                    g2.fillRoundRect(0, -10, 6, 4, 2, 2);
                }
                g2.setColor(kolor);
                g2.fillPolygon(skrzydla);
                g2.fillPolygon(ogon);
                g2.fillPolygon(kadlub);
                if (!cien) {
                    g2.setColor(BG_MAIN);
                    g2.drawPolygon(skrzydla);
                    g2.drawPolygon(kadlub);
                }
            }
        }

        private void rysujZagrozenieNaMapie(Graphics2D g2, int w, int h, int cy) {
            ZdarzenieLosowe z = silnik.getAktywneZdarzenie();
            if (z == null) {
                return;
            }
            String nazwaLow = z.getNazwa().toLowerCase(Locale.ROOT);

            if (z.getZagrozenie() == TypZagrozenia.OGRANICZENIE_RUCHU) {
                if (nazwaLow.contains("zamgl") || nazwaLow.contains("mgł")) {
                    for (int i = 0; i < 6; i++) {
                        int fx = pasX - 160 + (int) (Math.sin(czasAnimacjiSek * 0.35 + i * 1.1) * 55);
                        int fy = pasY - 38 + i * 24;
                        g2.setColor(new Color(203, 213, 225, 32 + (i % 2) * 14));
                        g2.fillRoundRect(fx, fy, 240 + i * 24, 28, 24, 24);
                    }
                    g2.setFont(new Font("Monospaced", Font.BOLD, 10));
                    g2.setColor(new Color(226, 232, 240, 190));
                    g2.drawString("LOW VISIBILITY / RVR < 400m", pasX - 110, pasY - 44);
                } else if (nazwaLow.contains("burz") || nazwaLow.contains("szkwa")) {
                    int dryf = (int) (Math.sin(czasAnimacjiSek * 0.3) * 35);
                    g2.setColor(new Color(30, 41, 59, 130));
                    g2.fillOval(pasX - 150 + dryf, 36, 230, 82);
                    g2.fillOval(pasX - 40 + dryf, 24, 260, 92);
                    g2.fillOval(pasX + 110 - dryf, 44, 200, 74);

                    g2.setColor(new Color(125, 211, 252, 95));
                    for (CzastkaPogody c : czastkiPogody) {
                        int x1 = (int) (c.u * w);
                        int y1 = (int) (c.v * h);
                        g2.drawLine(x1, y1, x1 - 9, y1 + (int) c.dlugosc);
                    }

                    if (czasTrwaniaBlyskawicy > 0.0) {
                        g2.setColor(new Color(254, 249, 195, 42));
                        g2.fillRect(0, 0, w, h);
                        int[] bx = {blyskawicaX, blyskawicaX - 14, blyskawicaX + 8, blyskawicaX - 18, blyskawicaX + 4};
                        int[] by = {52, 112, 154, 224, 285};
                        Stroke stara = g2.getStroke();
                        g2.setStroke(new BasicStroke(5f));
                        g2.setColor(new Color(250, 204, 21, 95));
                        g2.drawPolyline(bx, by, bx.length);
                        g2.setStroke(new BasicStroke(2f));
                        g2.setColor(Color.WHITE);
                        g2.drawPolyline(bx, by, bx.length);
                        g2.drawLine(bx[2], by[2], bx[2] + 24, by[2] + 38);
                        g2.setStroke(stara);
                    }
                } else if (nazwaLow.contains("wiatr")) {
                    g2.setColor(new Color(148, 163, 184, 85));
                    for (CzastkaPogody c : czastkiPogody) {
                        int x1 = (int) (c.u * w);
                        int y1 = (int) (c.v * h);
                        g2.drawLine(x1, y1, x1 + (int) (c.dlugosc * 1.2), y1 + 12);
                    }
                    Stroke stara = g2.getStroke();
                    g2.setStroke(new BasicStroke(1.6f));
                    g2.setColor(new Color(56, 189, 248, 80));
                    for (int i = 0; i < 4; i++) {
                        int gx = (int) (((czasAnimacjiSek * 120 + i * 210) % (w + 120)) - 60);
                        int gy = 95 + i * 110;
                        g2.drawArc(gx, gy, 54, 18, 15, 150);
                    }
                    g2.setStroke(stara);
                } else if (nazwaLow.contains("łączno")) {
                    for (int k = 0; k < 2; k++) {
                        double r = 18 + ((czasAnimacjiSek * 48 + k * 45) % 95);
                        int alpha = (int) ((1.0 - (r - 18) / 95.0) * 150);
                        g2.setColor(new Color(245, 158, 11, Math.max(0, alpha)));
                        g2.setStroke(new BasicStroke(1.8f));
                        g2.drawOval(pasX + pasW / 2 - (int) r, taxiY + 52 - (int) r, (int) (r * 2), (int) (r * 2));
                    }
                }
            } else if (z.getZagrozenie() == TypZagrozenia.RYZYKO_PTAKI) {
                if (nazwaLow.contains("turbulencj")) {
                    Stroke stara = g2.getStroke();
                    g2.setStroke(new BasicStroke(2f));
                    g2.setColor(new Color(245, 158, 11, 155));
                    for (int i = 0; i < 5; i++) {
                        int tx = pasX - 130 + (int) ((czasAnimacjiSek * 32 + i * 26) % 120);
                        int ty = cy - 28 + i * 14;
                        g2.drawArc(tx, ty, 26, 12, 0, 180);
                        g2.drawArc(tx + 26, ty, 26, 12, 180, 180);
                    }
                    g2.setStroke(stara);
                } else {
                    Stroke stara = g2.getStroke();
                    g2.setStroke(new BasicStroke(1.9f));
                    for (int i = 0; i < 12; i++) {
                        double faza = czasAnimacjiSek * (1.2 + (i % 3) * 0.25) + i * 0.65;
                        int cxStada = pasX + 18 + (i % 4) * 16;
                        int cyStada = pasY - 12 + (i % 3) * 12;
                        int px = cxStada + (int) (Math.cos(faza) * (28 + (i % 4) * 10));
                        int py = cyStada + (int) (Math.sin(faza * 1.3) * (14 + (i % 3) * 7));
                        int mach = (int) (Math.sin(czasAnimacjiSek * 13.0 + i * 1.4) * 4.5);
                        int skrz = 5 + (i % 2) * 2;
                        g2.setColor((i % 3 == 0) ? ACCENT_AMBER : ACCENT_GOLD);
                        g2.drawLine(px - skrz, py - mach, px, py);
                        g2.drawLine(px, py, px + skrz, py - mach);
                    }
                    g2.setStroke(stara);
                }
            }
        }

        private void rysujEfektyWybuchow(Graphics2D g2) {
            for (IskraWybuchu isk : iskry) {
                double p = Math.min(1.0, isk.wiekSek / isk.maxWiek);
                int alpha = Math.max(0, (int) ((1.0 - p) * 240));
                g2.setColor(new Color(isk.kolor.getRed(), isk.kolor.getGreen(), isk.kolor.getBlue(), alpha));
                g2.fillOval((int) isk.x - isk.rozmiar / 2, (int) isk.y - isk.rozmiar / 2, isk.rozmiar, isk.rozmiar);
            }
            for (EfektWybuchu ef : wybuchy) {
                double p = ef.wiekSek / ef.czasTrwaniaSek;
                int x = (int) ef.x;
                int y = (int) ef.y;

                int r1 = (int) (10 + p * 95);
                int alpha1 = Math.max(0, (int) ((1.0 - p) * 210));
                g2.setColor(new Color(249, 115, 22, alpha1));
                g2.setStroke(new BasicStroke(3f));
                g2.drawOval(x - r1, y - r1, r1 * 2, r1 * 2);

                if (p < 0.5) {
                    int rCore = (int) (14 + p * 44);
                    int alphaCore = Math.max(0, (int) ((1.0 - p * 2.0) * 215));
                    g2.setColor(new Color(254, 240, 138, alphaCore));
                    g2.fillOval(x - rCore / 2, y - rCore / 2, rCore, rCore);
                }

                g2.setFont(new Font("Monospaced", Font.BOLD, 12));
                g2.setColor(new Color(254, 226, 226, alpha1));
                g2.drawString("MAYDAY " + ef.numerLotu, x - 44, y - 24 - (int) (p * 18));
            }
        }

        private Color wyznaczKolorSamolotuPrzylotu(Lot lot) {
            ProfilSpalania profil = lot.getSamolot().getProfil();
            double divert = profil.getSpalanieDivertKg();
            if (lot.getPaliwoKg() <= divert) {
                return ACCENT_RED;
            }
            if (lot.getPaliwoKg() <= divert + 2.0 * profil.getSpalanieHoldingKgNaKrok()) {
                return ACCENT_AMBER;
            }
            return ACCENT_CYAN;
        }

        private void rysujLegende(Graphics2D g2, int x, int y) {
            g2.setFont(new Font("SansSerif", Font.PLAIN, 10));
            rysujElementLegendy(g2, x, y, ACCENT_CYAN, "Przylot");
            rysujElementLegendy(g2, x + 64, y, ACCENT_AMBER, "Niskie pal.");
            rysujElementLegendy(g2, x + 142, y, ACCENT_RED, "Kryt. [!]");
            rysujElementLegendy(g2, x + 206, y, ACCENT_VIOLET, "Odlot");
            rysujElementLegendy(g2, x + 258, y, ACCENT_GREEN, "Na pasie");
            g2.setColor(TEXT_MUTED);
            g2.drawString("|  [M] mały  [S] średni  [D] duży", x + 324, y);
        }

        private void rysujElementLegendy(Graphics2D g2, int x, int y, Color kolor, String opis) {
            g2.setColor(kolor);
            g2.fillOval(x, y - 8, 8, 8);
            g2.setColor(TEXT_MUTED);
            g2.drawString(opis, x + 12, y);
        }
    }
}