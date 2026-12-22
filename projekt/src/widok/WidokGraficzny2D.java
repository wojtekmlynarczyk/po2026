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

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.Stroke;
import java.awt.geom.AffineTransform;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class WidokGraficzny2D extends JFrame implements ObserwatorSymulacji {
    private static final Color BG_MAIN = new Color(11, 18, 32);
    private static final Color BG_PANEL = new Color(22, 33, 52);
    private static final Color BG_CARD = new Color(30, 41, 59);
    private static final Color BORDER_COLOR = new Color(51, 65, 85);
    private static final Color TEXT_PRIMARY = new Color(241, 245, 249);
    private static final Color TEXT_MUTED = new Color(148, 163, 184);

    private static final Color ACCENT_CYAN = new Color(56, 189, 248);
    private static final Color ACCENT_VIOLET = new Color(167, 139, 250);
    private static final Color ACCENT_GREEN = new Color(34, 197, 94);
    private static final Color ACCENT_AMBER = new Color(245, 158, 11);
    private static final Color ACCENT_RED = new Color(239, 68, 68);

    private static final int MINUTY_NA_TURE = 10;
    private static final String[] NAZWY_PREDKOSCI = {"PAUZA", "1x (5s)", "2x (2.5s)", "4x (1.25s)"};
    private static final int[] INTERWALY_MS = {0, 5000, 2500, 1250};
    private static final DateTimeFormatter FORMAT_CZASU = DateTimeFormatter.ofPattern("HH:mm");

    private final SilnikSymulacji silnik;
    private Timer autoTimer;
    private int indeksPredkosci = 1; // domyślnie 1x co 5 sekund

    private JLabel labelZegar;
    private JLabel labelStatusPasa;
    private JLabel labelStatystyki;
    private JButton btnPredkoscMinus;
    private JButton btnPredkoscPlus;
    private JLabel labelPredkosc;
    private JButton btnPauzaWznow;
    private JButton btnWyslijEkipe;
    private JButton btnZglosFod;

    private JPanel panelZdarzenia;
    private JLabel labelOpisZdarzenia;
    private JButton btnZamknijPasZdarzenie;
    private JButton btnRyzykujZdarzenie;

    private PanelMapy2D panelMapy;
    private JPanel panelListaAktywnych;
    private JPanel panelListaHistorii;
    private JTextArea poleLogow;

    public WidokGraficzny2D(SilnikSymulacji silnik) {
        super("EPKK Kraków-Balice — Symulator ATC 2D (Auto-tury)");
        this.silnik = silnik;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1380, 860);
        setMinimumSize(new Dimension(1120, 720));
        setLocationRelativeTo(null);
        getContentPane().setBackground(BG_MAIN);
        setLayout(new BorderLayout(0, 0));

        this.autoTimer = new Timer(INTERWALY_MS[indeksPredkosci], e -> {
            if (!silnik.czyWymagaDecyzjiZdarzenia()) {
                silnik.wykonajKrok(MINUTY_NA_TURE);
            } else {
                autoTimer.stop();
                odswiezPrzyciskiTempa();
            }
        });

        zbudujInterfejs();
        odswiezWidok(silnik.getLotnisko());
        autoTimer.start();
    }

    private void zbudujInterfejs() {
        JPanel goraKontener = new JPanel();
        goraKontener.setLayout(new BoxLayout(goraKontener, BoxLayout.Y_AXIS));
        goraKontener.setBackground(BG_MAIN);

        goraKontener.add(zbudujPasekGorny());
        goraKontener.add(zbudujPasekZdarzenia());
        add(goraKontener, BorderLayout.NORTH);

        panelMapy = new PanelMapy2D();
        panelMapy.setMinimumSize(new Dimension(560, 400));

        JTabbedPane zakladki = new JTabbedPane();
        zakladki.setBackground(BG_PANEL);
        zakladki.setForeground(TEXT_PRIMARY);
        zakladki.setFont(new Font("SansSerif", Font.BOLD, 13));

        panelListaAktywnych = new JPanel();
        panelListaAktywnych.setLayout(new BoxLayout(panelListaAktywnych, BoxLayout.Y_AXIS));
        panelListaAktywnych.setBackground(BG_MAIN);
        panelListaAktywnych.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollAktywne = new JScrollPane(panelListaAktywnych);
        scrollAktywne.setBorder(null);
        scrollAktywne.getViewport().setBackground(BG_MAIN);
        scrollAktywne.getVerticalScrollBar().setUnitIncrement(16);

        panelListaHistorii = new JPanel();
        panelListaHistorii.setLayout(new BoxLayout(panelListaHistorii, BoxLayout.Y_AXIS));
        panelListaHistorii.setBackground(BG_MAIN);
        panelListaHistorii.setBorder(new EmptyBorder(10, 10, 10, 10));

        JScrollPane scrollHistoria = new JScrollPane(panelListaHistorii);
        scrollHistoria.setBorder(null);
        scrollHistoria.getViewport().setBackground(BG_MAIN);
        scrollHistoria.getVerticalScrollBar().setUnitIncrement(16);

        zakladki.addTab("Aktywne operacje (Przyloty / Odloty)", scrollAktywne);
        zakladki.addTab("Archiwum / Divert / Awarie", scrollHistoria);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panelMapy, zakladki);
        split.setResizeWeight(0.56);
        split.setDividerSize(6);
        split.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, BORDER_COLOR));
        split.setBackground(BG_MAIN);
        add(split, BorderLayout.CENTER);

        add(zbudujPanelLogow(), BorderLayout.SOUTH);
    }

    private JPanel zbudujPasekGorny() {
        JPanel bar = new JPanel(new BorderLayout(14, 8));
        bar.setBackground(BG_PANEL);
        bar.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel lewa = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        lewa.setOpaque(false);

        JLabel tytul = new JLabel("EPKK ATC");
        tytul.setFont(new Font("SansSerif", Font.BOLD, 18));
        tytul.setForeground(ACCENT_CYAN);
        lewa.add(tytul);

        labelZegar = new JLabel("08:00");
        labelZegar.setFont(new Font("Monospaced", Font.BOLD, 20));
        labelZegar.setForeground(TEXT_PRIMARY);
        labelZegar.setOpaque(true);
        labelZegar.setBackground(BG_MAIN);
        labelZegar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_COLOR, 1),
                new EmptyBorder(4, 12, 4, 12)
        ));
        lewa.add(labelZegar);

        labelStatusPasa = new JLabel("PAS 07/25: WOLNY");
        labelStatusPasa.setFont(new Font("SansSerif", Font.BOLD, 12));
        labelStatusPasa.setOpaque(true);
        labelStatusPasa.setBorder(new EmptyBorder(6, 10, 6, 10));
        lewa.add(labelStatusPasa);

        labelStatystyki = new JLabel("");
        labelStatystyki.setFont(new Font("SansSerif", Font.PLAIN, 12));
        labelStatystyki.setForeground(TEXT_MUTED);
        lewa.add(labelStatystyki);

        JPanel prawa = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        prawa.setOpaque(false);

        btnPredkoscMinus = stworzPrzycisk("-", BG_CARD, TEXT_PRIMARY);
        btnPredkoscMinus.setPreferredSize(new Dimension(36, 34));
        btnPredkoscMinus.addActionListener(e -> zmienPredkosc(-1));
        prawa.add(btnPredkoscMinus);

        labelPredkosc = new JLabel(NAZWY_PREDKOSCI[indeksPredkosci]);
        labelPredkosc.setFont(new Font("Monospaced", Font.BOLD, 12));
        labelPredkosc.setForeground(TEXT_PRIMARY);
        labelPredkosc.setBorder(new EmptyBorder(0, 6, 0, 6));
        prawa.add(labelPredkosc);

        btnPredkoscPlus = stworzPrzycisk("+", BG_CARD, TEXT_PRIMARY);
        btnPredkoscPlus.setPreferredSize(new Dimension(36, 34));
        btnPredkoscPlus.addActionListener(e -> zmienPredkosc(1));
        prawa.add(btnPredkoscPlus);

        btnPauzaWznow = stworzPrzycisk("Pauza", new Color(3, 105, 161), Color.WHITE);
        btnPauzaWznow.addActionListener(e -> {
            if (autoTimer.isRunning()) {
                autoTimer.stop();
            } else if (!silnik.czyWymagaDecyzjiZdarzenia()) {
                if (indeksPredkosci == 0) {
                    indeksPredkosci = 1;
                }
                zastosujInterwalTimera();
                autoTimer.start();
            }
            odswiezPrzyciskiTempa();
        });
        prawa.add(btnPauzaWznow);

        btnWyslijEkipe = stworzPrzycisk("Wyślij ekipę", new Color(180, 83, 9), Color.WHITE);
        btnWyslijEkipe.addActionListener(e -> silnik.wyslijEkipeNaPas());
        prawa.add(btnWyslijEkipe);

        btnZglosFod = stworzPrzycisk("Zgłoś FOD", new Color(185, 28, 28), Color.WHITE);
        btnZglosFod.addActionListener(e -> silnik.zglosFOD());
        prawa.add(btnZglosFod);

        bar.add(lewa, BorderLayout.WEST);
        bar.add(prawa, BorderLayout.EAST);
        return bar;
    }

    private void zmienPredkosc(int delta) {
        int nowy = Math.max(0, Math.min(NAZWY_PREDKOSCI.length - 1, indeksPredkosci + delta));
        indeksPredkosci = nowy;
        if (indeksPredkosci == 0) {
            autoTimer.stop();
        } else {
            zastosujInterwalTimera();
            if (!silnik.czyWymagaDecyzjiZdarzenia() && !autoTimer.isRunning()) {
                autoTimer.start();
            }
        }
        odswiezPrzyciskiTempa();
    }

    private void zastosujInterwalTimera() {
        int ms = INTERWALY_MS[indeksPredkosci];
        if (ms > 0) {
            autoTimer.setDelay(ms);
            autoTimer.setInitialDelay(ms);
        }
    }

    private void odswiezPrzyciskiTempa() {
        labelPredkosc.setText(NAZWY_PREDKOSCI[indeksPredkosci]);
        btnPredkoscMinus.setEnabled(indeksPredkosci > 0);
        btnPredkoscPlus.setEnabled(indeksPredkosci < NAZWY_PREDKOSCI.length - 1);

        if (silnik.czyWymagaDecyzjiZdarzenia()) {
            btnPauzaWznow.setText("Czeka na decyzję");
            btnPauzaWznow.setEnabled(false);
        } else {
            btnPauzaWznow.setEnabled(true);
            btnPauzaWznow.setText(autoTimer.isRunning() ? "Pauza" : "Wznów");
        }
    }

    private JPanel zbudujPasekZdarzenia() {
        panelZdarzenia = new JPanel(new BorderLayout(12, 6));
        panelZdarzenia.setBackground(new Color(127, 29, 29));
        panelZdarzenia.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, ACCENT_AMBER),
                new EmptyBorder(8, 16, 8, 16)
        ));

        labelOpisZdarzenia = new JLabel("");
        labelOpisZdarzenia.setFont(new Font("SansSerif", Font.BOLD, 13));
        labelOpisZdarzenia.setForeground(new Color(254, 243, 199));

        JPanel akcje = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        akcje.setOpaque(false);

        btnZamknijPasZdarzenie = stworzPrzycisk("Zamknij pas (wyślij służby)", new Color(220, 38, 38), Color.WHITE);
        btnZamknijPasZdarzenie.addActionListener(e -> {
            silnik.decyzjaZamknijPasDlaZdarzenia();
            if (indeksPredkosci > 0 && !autoTimer.isRunning()) {
                autoTimer.start();
            }
            odswiezPrzyciskiTempa();
        });

        btnRyzykujZdarzenie = stworzPrzycisk("Zostaw otwarty (Ryzykuj)", new Color(217, 119, 6), Color.WHITE);
        btnRyzykujZdarzenie.addActionListener(e -> {
            silnik.decyzjaIgnorujZdarzenie();
            if (indeksPredkosci > 0 && !autoTimer.isRunning()) {
                autoTimer.start();
            }
            odswiezPrzyciskiTempa();
        });

        akcje.add(btnZamknijPasZdarzenie);
        akcje.add(btnRyzykujZdarzenie);

        panelZdarzenia.add(labelOpisZdarzenia, BorderLayout.CENTER);
        panelZdarzenia.add(akcje, BorderLayout.EAST);
        panelZdarzenia.setVisible(false);
        return panelZdarzenia;
    }

    private JPanel zbudujPanelLogow() {
        JPanel kontener = new JPanel(new BorderLayout());
        kontener.setBackground(BG_PANEL);
        kontener.setBorder(new EmptyBorder(6, 12, 8, 12));
        kontener.setPreferredSize(new Dimension(100, 125));

        JLabel naglowek = new JLabel("KOMUNIKATY ATC / DZIENNIK OPERACJI");
        naglowek.setFont(new Font("SansSerif", Font.BOLD, 11));
        naglowek.setForeground(TEXT_MUTED);
        naglowek.setBorder(new EmptyBorder(0, 0, 4, 0));

        poleLogow = new JTextArea();
        poleLogow.setEditable(false);
        poleLogow.setBackground(BG_MAIN);
        poleLogow.setForeground(new Color(203, 213, 225));
        poleLogow.setFont(new Font("Monospaced", Font.PLAIN, 12));
        poleLogow.setLineWrap(true);
        poleLogow.setWrapStyleWord(true);
        poleLogow.setBorder(new EmptyBorder(6, 8, 6, 8));

        JScrollPane scroll = new JScrollPane(poleLogow);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_COLOR, 1));

        kontener.add(naglowek, BorderLayout.NORTH);
        kontener.add(scroll, BorderLayout.CENTER);
        return kontener;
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
        labelZegar.setText(silnik.getZegar().toString());
        PasStartowy pas = lotnisko.getPasStartowy();
        StatusPasa statusPasa = pas.getStatus();

        String tekstPasa = "PAS " + pas.getOznaczenie() + ": " + statusPasa;
        if (pas.getZajmujacyLot() != null) {
            tekstPasa += " (" + pas.getZajmujacyLot().getNumerLotu() + ")";
        } else if (silnik.getPozostaleTuryBlokady() > 0) {
            String ekipa = silnik.getNazwaAktywnejEkipy() != null ? silnik.getNazwaAktywnejEkipy() : "Blokada";
            tekstPasa += " | " + ekipa + " (" + silnik.getPozostaleTuryBlokady() + " tur)";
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
        btnWyslijEkipe.setEnabled(zablokowany && !silnik.isEkipaWTrakcie());
        btnWyslijEkipe.setText(silnik.isEkipaWTrakcie()
                ? "Ekipa pracuje (" + silnik.getPozostaleTuryBlokady() + "t)"
                : "Wyślij ekipę (" + Math.max(1, silnik.getPozostaleTuryBlokady()) + "t)");
        btnZglosFod.setEnabled(!zablokowany);

        labelStatystyki.setText(String.format(
                "Zakończone: %d  |  Divert: %d  |  Awarie: %d  |  Kolejka: %d",
                lotnisko.getZakonczoneLoty().size(),
                lotnisko.getPrzekierowaneLoty().size(),
                lotnisko.getZdarzeniaAwaryjne().size(),
                silnik.getKolejkaZgod().size()
        ));

        ZdarzenieLosowe zdarzenie = silnik.getAktywneZdarzenie();
        if (silnik.czyWymagaDecyzjiZdarzenia() && zdarzenie != null) {
            autoTimer.stop();
            panelZdarzenia.setBackground(new Color(127, 29, 29));
            labelOpisZdarzenia.setText("[!] ZDARZENIE [" + zdarzenie.getId() + "]: " + zdarzenie.getNazwa()
                    + " — auto-tury wstrzymane, zdecyduj!");
            btnZamknijPasZdarzenie.setVisible(true);
            btnRyzykujZdarzenie.setVisible(true);
            panelZdarzenia.setVisible(true);
        } else if (silnik.czyRyzykoZaakceptowane() && zdarzenie != null) {
            panelZdarzenia.setBackground(new Color(120, 53, 15));
            labelOpisZdarzenia.setText("[!] RYZYKO AKTYWNE: " + zdarzenie.getNazwa());
            btnZamknijPasZdarzenie.setVisible(true);
            btnRyzykujZdarzenie.setVisible(false);
            panelZdarzenia.setVisible(true);
        } else {
            panelZdarzenia.setVisible(false);
        }

        odswiezPrzyciskiTempa();
        przebudujListeAktywnych(lotnisko);
        przebudujListeHistorii(lotnisko);
        panelMapy.repaint();
    }

    private void przebudujListeAktywnych(LotniskoEPKK lotnisko) {
        panelListaAktywnych.removeAll();
        List<Lot> przyloty = lotnisko.getAktywneLoty();
        List<Lot> odloty = lotnisko.getKolejkaOdlotow();

        panelListaAktywnych.add(stworzNaglowekSekcji("PRZYLOTY (" + przyloty.size() + ")", ACCENT_CYAN));
        if (przyloty.isEmpty()) {
            panelListaAktywnych.add(stworzPustyKomunikat("Brak aktywnych przylotów — auto-tury czekają na ruch."));
        } else {
            for (Lot lot : przyloty) {
                panelListaAktywnych.add(stworzKarteLotu(lot));
                panelListaAktywnych.add(Box.createVerticalStrut(8));
            }
        }

        panelListaAktywnych.add(Box.createVerticalStrut(12));
        panelListaAktywnych.add(stworzNaglowekSekcji("ODLOTY / KOLEJKA DO STARTU (" + odloty.size() + ")", ACCENT_VIOLET));
        if (odloty.isEmpty()) {
            panelListaAktywnych.add(stworzPustyKomunikat("Brak oczekujących odlotów."));
        } else {
            for (Lot lot : odloty) {
                panelListaAktywnych.add(stworzKarteLotu(lot));
                panelListaAktywnych.add(Box.createVerticalStrut(8));
            }
        }

        panelListaAktywnych.add(Box.createVerticalGlue());
        panelListaAktywnych.revalidate();
        panelListaAktywnych.repaint();
    }

    private void przebudujListeHistorii(LotniskoEPKK lotnisko) {
        panelListaHistorii.removeAll();
        dodajSekcjeHistorii("ZAKOŃCZONE (" + lotnisko.getZakonczoneLoty().size() + ")", lotnisko.getZakonczoneLoty(), ACCENT_GREEN);
        dodajSekcjeHistorii("PRZEKIEROWANE / DIVERT (" + lotnisko.getPrzekierowaneLoty().size() + ")", lotnisko.getPrzekierowaneLoty(), ACCENT_AMBER);
        dodajSekcjeHistorii("WYPADKI / AWARIE (" + lotnisko.getZdarzeniaAwaryjne().size() + ")", lotnisko.getZdarzeniaAwaryjne(), ACCENT_RED);
        panelListaHistorii.add(Box.createVerticalGlue());
        panelListaHistorii.revalidate();
        panelListaHistorii.repaint();
    }

    private void dodajSekcjeHistorii(String tytul, List<Lot> lista, Color kolor) {
        panelListaHistorii.add(stworzNaglowekSekcji(tytul, kolor));
        if (lista.isEmpty()) {
            panelListaHistorii.add(stworzPustyKomunikat("(brak)"));
        } else {
            for (Lot lot : lista) {
                JLabel wpis = new JLabel("  • " + lot.toString());
                wpis.setFont(new Font("Monospaced", Font.PLAIN, 12));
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

        JPanel karta = new JPanel(new BorderLayout(8, 6));
        karta.setBackground(BG_CARD);
        karta.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(obramowanie, naPasie ? 2 : 1),
                new EmptyBorder(8, 10, 8, 10)
        ));
        karta.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        karta.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel gora = new JPanel(new BorderLayout(8, 0));
        gora.setOpaque(false);

        String opoznienieTxt = lot.getOpoznienieMin() > 0 ? " (+" + lot.getOpoznienieMin() + "m)" : "";
        String kierunekTag = czyPrzylot ? "▼ PRZYLOT" : "▲ ODLOT";
        JLabel lewyNaglowek = new JLabel(lot.getNumerLotu() + "   " + kierunekTag + "  "
                + lot.getPlanowanyCzas().format(FORMAT_CZASU) + opoznienieTxt);
        lewyNaglowek.setFont(new Font("SansSerif", Font.BOLD, 13));
        lewyNaglowek.setForeground(czyPrzylot ? ACCENT_CYAN : ACCENT_VIOLET);

        JLabel statusLabel = new JLabel(lot.getStatus().name());
        statusLabel.setFont(new Font("Monospaced", Font.BOLD, 11));
        statusLabel.setForeground(naPasie ? ACCENT_GREEN : TEXT_MUTED);

        gora.add(lewyNaglowek, BorderLayout.WEST);
        gora.add(statusLabel, BorderLayout.EAST);

        JPanel srodek = new JPanel(new BorderLayout(8, 0));
        srodek.setOpaque(false);

        JLabel infoSamolot = new JLabel(lot.getSamolot().getZnakWywolawczy() + " • "
                + lot.getSamolot().getModel() + " [" + lot.getSamolot().getProfil().getKategoria() + "]");
        infoSamolot.setFont(new Font("SansSerif", Font.PLAIN, 12));
        infoSamolot.setForeground(TEXT_PRIMARY);
        srodek.add(infoSamolot, BorderLayout.WEST);

        if (czyPrzylot) {
            srodek.add(stworzWskaznikPaliwa(lot), BorderLayout.EAST);
        }

        JPanel dol = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dol.setOpaque(false);

        if (naPasie) {
            JLabel aktywny = new JLabel("● OPERACJA NA PASIE W TOKU");
            aktywny.setFont(new Font("SansSerif", Font.BOLD, 12));
            aktywny.setForeground(ACCENT_GREEN);
            dol.add(aktywny);
        } else {
            String tekstZgody = czyPrzylot ? "Zgoda na lądowanie" : "Zgoda na start";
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
                    pozKolejki > 0 ? "Czekaj (zdejmij)" : "Czekaj",
                    new Color(71, 85, 105),
                    TEXT_PRIMARY
            );
            btnCzekaj.setEnabled(pozKolejki > 0);
            btnCzekaj.addActionListener(e -> silnik.usunZKolejkiZgod(lot.getNumerLotu()));
            dol.add(btnCzekaj);

            if (czyPrzylot) {
                JButton btnDivert = stworzPrzycisk("Przekieruj (Divert)", new Color(180, 83, 9), Color.WHITE);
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
            napis = String.format(" [!] PALIWO: %.0f kg ", paliwo);
        } else if (paliwo <= ostrzezenie) {
            tlo = new Color(146, 64, 14);
            tekst = new Color(254, 243, 199);
            napis = String.format(" PALIWO: %.0f kg ", paliwo);
        } else {
            tlo = new Color(22, 101, 52);
            tekst = new Color(220, 252, 231);
            napis = String.format(" PALIWO: %.0f kg ", paliwo);
        }

        JLabel badge = new JLabel(napis);
        badge.setFont(new Font("Monospaced", Font.BOLD, 12));
        badge.setOpaque(true);
        badge.setBackground(tlo);
        badge.setForeground(tekst);
        badge.setBorder(BorderFactory.createLineBorder(paliwo <= divert ? ACCENT_RED : BORDER_COLOR, 1));
        return badge;
    }

    private JLabel stworzNaglowekSekcji(String tekst, Color kolor) {
        JLabel label = new JLabel(tekst);
        label.setFont(new Font("SansSerif", Font.BOLD, 12));
        label.setForeground(kolor);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(4, 2, 6, 2));
        return label;
    }

    private JLabel stworzPustyKomunikat(String tekst) {
        JLabel label = new JLabel("  " + tekst);
        label.setFont(new Font("SansSerif", Font.ITALIC, 12));
        label.setForeground(TEXT_MUTED);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(new EmptyBorder(2, 2, 6, 2));
        return label;
    }

    private JButton stworzPrzycisk(String tekst, Color tlo, Color kolorTekstu) {
        JButton btn = new JButton(tekst);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(tlo);
        btn.setForeground(kolorTekstu);
        btn.setOpaque(true);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(tlo.brighter(), 1),
                new EmptyBorder(5, 10, 5, 10)
        ));
        return btn;
    }

    private class PanelMapy2D extends JPanel {
        PanelMapy2D() {
            setBackground(BG_MAIN);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();
            int cx = w / 2;
            int cy = (int) (h * 0.50);

            LotniskoEPKK lotnisko = silnik.getLotnisko();
            PasStartowy pas = lotnisko.getPasStartowy();

            rysujTloRadaru(g2, w, h, cx, cy);

            int pasW = Math.min(460, (int) (w * 0.62));
            int pasH = 52;
            int pasX = cx - pasW / 2;
            int pasY = cy - pasH / 2;

            rysujInfrastruktureLotniska(g2, pasX, pasY, pasW, pasH, pas.getStatus());
            rysujZagrozenieNaMapie(g2, pasX, pasY, pasW, pasH);

            Lot zajmujacy = pas.getZajmujacyLot();
            if (zajmujacy != null) {
                int xSamolotu = (zajmujacy.getStatus() == StatusLotu.LADOWANIE)
                        ? pasX + (int) (pasW * 0.35)
                        : pasX + (int) (pasW * 0.62);
                rysujSamolot(g2, xSamolotu, cy, 0.0, ACCENT_GREEN, zajmujacy, 0, true);
            }

            List<Lot> przylotyWPolu = new ArrayList<>();
            for (Lot lot : lotnisko.getAktywneLoty()) {
                if (lot != zajmujacy) {
                    przylotyWPolu.add(lot);
                }
            }
            for (int i = 0; i < przylotyWPolu.size(); i++) {
                Lot lot = przylotyWPolu.get(i);
                int col = i % 3;
                int row = i / 3;
                int px = Math.max(70, pasX - 30 + col * 155);
                int py = Math.max(75, pasY - 95 - row * 68);
                int poz = silnik.pobierzPozycjeWKolejce(lot);
                Color kolor = wyznaczKolorSamolotuPrzylotu(lot);
                rysujSamolot(g2, px, py, Math.toRadians(18), kolor, lot, poz, false);
            }

            List<Lot> odlotyNaPlycie = new ArrayList<>();
            for (Lot lot : lotnisko.getKolejkaOdlotow()) {
                if (lot != zajmujacy) {
                    odlotyNaPlycie.add(lot);
                }
            }
            int taxiY = pasY + pasH + 62;
            for (int i = 0; i < odlotyNaPlycie.size(); i++) {
                Lot lot = odlotyNaPlycie.get(i);
                int px = pasX + 55 + (i % 4) * 115;
                int py = taxiY + (i / 4) * 58;
                int poz = silnik.pobierzPozycjeWKolejce(lot);
                rysujSamolot(g2, px, py, Math.toRadians(-15), ACCENT_VIOLET, lot, poz, false);
            }

            rysujLegende(g2, 16, h - 22);
            g2.dispose();
        }

        private void rysujTloRadaru(Graphics2D g2, int w, int h, int cx, int cy) {
            g2.setColor(new Color(17, 27, 46));
            for (int x = 40; x < w; x += 40) {
                g2.drawLine(x, 0, x, h);
            }
            for (int y = 40; y < h; y += 40) {
                g2.drawLine(0, y, w, y);
            }

            g2.setColor(new Color(30, 58, 95, 110));
            int maxR = Math.min(w, h) / 2 - 20;
            for (int r = 90; r <= maxR; r += 90) {
                g2.drawOval(cx - r, cy - r, r * 2, r * 2);
            }

            g2.setFont(new Font("Monospaced", Font.BOLD, 12));
            g2.setColor(new Color(100, 116, 139));
            g2.drawString("RADAR TMA KRAKÓW • EPKK (AUTO-TURY)", 16, 24);
        }

        private void rysujInfrastruktureLotniska(Graphics2D g2, int pasX, int pasY, int pasW, int pasH, StatusPasa status) {
            int cy = pasY + pasH / 2;

            Stroke stara = g2.getStroke();
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{8, 8}, 0));
            g2.setColor(new Color(56, 189, 248, 120));
            g2.drawLine(20, cy, pasX - 10, cy);
            g2.setColor(new Color(167, 139, 250, 120));
            g2.drawLine(pasX + pasW + 10, cy, getWidth() - 20, cy);
            g2.setStroke(stara);

            g2.setFont(new Font("Monospaced", Font.PLAIN, 11));
            g2.setColor(ACCENT_CYAN);
            g2.drawString("ILS 07 ►", 24, cy - 8);
            g2.setColor(ACCENT_VIOLET);
            g2.drawString("SID 25 ►", getWidth() - 80, cy - 8);

            int taxiY = pasY + pasH + 62;
            g2.setColor(new Color(30, 41, 59));
            g2.setStroke(new BasicStroke(16f));
            g2.drawLine(pasX + 20, taxiY, pasX + pasW - 20, taxiY);
            g2.drawLine(pasX + 24, pasY + pasH, pasX + 24, taxiY);
            g2.drawLine(pasX + pasW / 2, pasY + pasH, pasX + pasW / 2, taxiY);
            g2.drawLine(pasX + pasW - 24, pasY + pasH, pasX + pasW - 24, taxiY);

            g2.setColor(new Color(234, 179, 8, 160));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawLine(pasX + 20, taxiY, pasX + pasW - 20, taxiY);
            g2.setStroke(stara);

            int termW = 190;
            int termH = 34;
            int termX = pasX + (pasW - termW) / 2;
            int termY = taxiY + 26;
            g2.setColor(new Color(30, 41, 59));
            g2.fillRoundRect(termX, termY, termW, termH, 8, 8);
            g2.setColor(BORDER_COLOR);
            g2.drawRoundRect(termX, termY, termW, termH, 8, 8);
            g2.setColor(TEXT_MUTED);
            g2.setFont(new Font("SansSerif", Font.BOLD, 11));
            g2.drawString("TERMINAL EPKK / PŁYTA", termX + 26, termY + 21);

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

            g2.setColor(new Color(226, 232, 240, 190));
            for (int dy = 7; dy <= pasH - 11; dy += 8) {
                g2.fillRect(pasX + 8, pasY + dy, 16, 4);
                g2.fillRect(pasX + pasW - 24, pasY + dy, 16, 4);
            }

            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{14, 12}, 0));
            g2.drawLine(pasX + 55, cy, pasX + pasW - 55, cy);
            g2.setStroke(stara);

            g2.setFont(new Font("Monospaced", Font.BOLD, 14));
            g2.drawString("07", pasX + 30, cy + 5);
            g2.drawString("25", pasX + pasW - 48, cy + 5);

            if (status == StatusPasa.ZABLOKOWANY_FOD || status == StatusPasa.ZAMKNIETY_WYPADEK) {
                g2.setColor(new Color(239, 68, 68, 70));
                g2.fillRoundRect(pasX, pasY, pasW, pasH, 6, 6);
                String etykieta = (silnik.getNazwaAktywnejEkipy() != null ? silnik.getNazwaAktywnejEkipy() : status.name())
                        + " (" + silnik.getPozostaleTuryBlokady() + " tur)";
                g2.setColor(new Color(254, 202, 202));
                g2.setFont(new Font("SansSerif", Font.BOLD, 12));
                g2.drawString(etykieta, pasX + 26, cy + 5);
            }
        }

        private void rysujZagrozenieNaMapie(Graphics2D g2, int pasX, int pasY, int pasW, int pasH) {
            ZdarzenieLosowe z = silnik.getAktywneZdarzenie();
            if (z == null) {
                return;
            }
            String tekst = "[!] " + z.getNazwa();
            g2.setFont(new Font("SansSerif", Font.BOLD, 12));
            int tw = g2.getFontMetrics().stringWidth(tekst) + 24;
            int bx = (getWidth() - tw) / 2;
            int by = 36;

            g2.setColor(silnik.czyWymagaDecyzjiZdarzenia() ? new Color(185, 28, 28, 220) : new Color(180, 83, 9, 210));
            g2.fillRoundRect(bx, by, tw, 26, 8, 8);
            g2.setColor(Color.WHITE);
            g2.drawString(tekst, bx + 12, by + 17);

            if (z.getZagrozenie() == TypZagrozenia.RYZYKO_PTAKI) {
                g2.setColor(ACCENT_AMBER);
                g2.setStroke(new BasicStroke(2f));
                int[][] ptaki = {{pasX + 40, pasY - 14}, {pasX + 60, pasY - 22}, {pasX + 78, pasY - 12}};
                for (int[] p : ptaki) {
                    g2.drawLine(p[0] - 6, p[1] - 4, p[0], p[1]);
                    g2.drawLine(p[0], p[1], p[0] + 6, p[1] - 4);
                }
            }
        }

        private void rysujSamolot(Graphics2D g2, int x, int y, double katRad, Color kolor, Lot lot, int pozKolejki, boolean naPasie) {
            double skala = switch (lot.getSamolot().getProfil().getKategoria()) {
                case MALY -> 0.78;
                case SREDNI -> 1.0;
                case DUZY -> 1.28;
            };

            boolean krytycznePaliwo = lot.getKierunek() == RodzajOperacji.PRZYLOT
                    && lot.czyWymagaDivertu(lot.getSamolot().getProfil());
            if (naPasie || krytycznePaliwo) {
                g2.setColor(naPasie ? new Color(34, 197, 94, 70) : new Color(239, 68, 68, 85));
                g2.fillOval(x - 18, y - 18, 36, 36);
            }

            AffineTransform stary = g2.getTransform();
            g2.translate(x, y);
            g2.rotate(katRad);
            g2.scale(skala, skala);

            Polygon ksztalt = new Polygon(
                    new int[]{14, 4, -2, -6, -12, -14, -12, -6, -2, 4},
                    new int[]{0, 3, 13, 13, 3, 7, 0, -13, -13, -3},
                    10
            );
            g2.setColor(kolor);
            g2.fillPolygon(ksztalt);
            g2.setColor(BG_MAIN);
            g2.drawPolygon(ksztalt);
            g2.setTransform(stary);

            String katLitera = lot.getSamolot().getProfil().getKategoria() == KategoriaSamolotu.MALY ? "M"
                    : (lot.getSamolot().getProfil().getKategoria() == KategoriaSamolotu.DUZY ? "D" : "S");
            String tag = lot.getNumerLotu() + " [" + katLitera + "]";
            if (pozKolejki > 0) {
                tag += " #" + pozKolejki;
            }
            if (krytycznePaliwo) {
                tag += " !";
            }

            g2.setFont(new Font("Monospaced", Font.BOLD, 11));
            int tw = g2.getFontMetrics().stringWidth(tag) + 10;
            int tx = x - tw / 2;
            int ty = y + 20;

            g2.setColor(new Color(15, 23, 42, 225));
            g2.fillRoundRect(tx, ty, tw, 18, 6, 6);
            g2.setColor(krytycznePaliwo ? ACCENT_RED : kolor);
            g2.drawRoundRect(tx, ty, tw, 18, 6, 6);
            g2.setColor(krytycznePaliwo ? new Color(254, 202, 202) : TEXT_PRIMARY);
            g2.drawString(tag, tx + 5, ty + 13);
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
            g2.setFont(new Font("SansSerif", Font.PLAIN, 11));
            rysujElementLegendy(g2, x, y, ACCENT_CYAN, "Przylot (OK)");
            rysujElementLegendy(g2, x + 95, y, ACCENT_AMBER, "Niskie paliwo");
            rysujElementLegendy(g2, x + 195, y, ACCENT_RED, "Krytyczne [!]");
            rysujElementLegendy(g2, x + 295, y, ACCENT_VIOLET, "Odlot");
            rysujElementLegendy(g2, x + 360, y, ACCENT_GREEN, "Na pasie");
        }

        private void rysujElementLegendy(Graphics2D g2, int x, int y, Color kolor, String opis) {
            g2.setColor(kolor);
            g2.fillOval(x, y - 9, 9, 9);
            g2.setColor(TEXT_MUTED);
            g2.drawString(opis, x + 14, y);
        }
    }
}