package eposta;

import static sayfa.Html.guvenli;
import static sayfa.Html.para;

import model.AltSiparis;
import model.SiparisKalemi;

class MailSablonu {

    private MailSablonu() {}

    static String olustur(Gonderen gonderen, String baslik, String icerik) {
        return (
            "<!DOCTYPE html><html lang='tr'><head><meta charset='utf-8'></head>" +
            "<body style='margin:0;background:#ffffff;color:#10233f;font:16px/1.55 Arial,sans-serif'>" +
            "<div style='max-width:560px;margin:0 auto;padding:24px 20px'>" +
            "<p style='margin:0 0 24px;padding-bottom:12px;border-bottom:4px solid " +
            gonderen.getRenk() +
            ";font-size:22px;font-weight:bold;color:" +
            gonderen.getRenk() +
            "'>" +
            gonderen.getAd() +
            "</p><h1 style='margin:0 0 14px;font-size:21px;line-height:1.3'>" +
            baslik +
            "</h1>" +
            icerik +
            "<p style='margin:32px 0 0;padding-top:12px;border-top:1px solid #dcd8de;font-size:13px;color:#56616f'>" +
            "SGM bir öğrenci projesidir. MarmaraBank gerçek bir banka değildir, gerçek para hareketi olmaz.</p></div></body></html>"
        );
    }

    static String paragraf(String html) {
        return "<p style='margin:0 0 14px'>" + html + "</p>";
    }

    static String kod(String kod) {
        return "<p style='margin:20px 0;font-size:34px;font-weight:bold;letter-spacing:8px'>" + kod + "</p>";
    }

    static String kalemTablosu(AltSiparis altSiparis) {
        StringBuilder html = new StringBuilder(
            "<table style='width:100%;border-collapse:collapse;margin:0 0 18px'><tr>" +
                "<th colspan='2' style='text-align:left;padding:6px 0;border-bottom:2px solid #10233f'>" +
                guvenli(altSiparis.getSatici().getMagazaAdi()) +
                "</th></tr>"
        );
        for (SiparisKalemi kalem : altSiparis.getKalemler()) {
            html.append(
                satir(
                    guvenli(kalem.getIlan().getUrun().getAd()) + " × " + kalem.getAdet(),
                    para(kalem.getTutar())
                )
            );
        }
        return html.append("</table>").toString();
    }

    static String bilgiTablosu(String[][] satirlar) {
        StringBuilder html = new StringBuilder(
            "<table style='width:100%;border-collapse:collapse;margin:0 0 18px'>"
        );
        for (String[] satir : satirlar) html.append(satir(satir[0], satir[1]));
        return html.append("</table>").toString();
    }

    private static String satir(String sol, String sag) {
        return (
            "<tr><td style='padding:6px 12px 6px 0;border-bottom:1px solid #dcd8de'>" +
            sol +
            "</td><td style='padding:6px 0;border-bottom:1px solid #dcd8de;text-align:right'>" +
            sag +
            "</td></tr>"
        );
    }
}
