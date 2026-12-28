package eposta;

import static sayfa.Html.guvenli;
import static sayfa.Html.para;
import static sayfa.Html.ucretSatirlari;

import model.AltSiparis;
import model.Siparis;
import model.SiparisKalemi;

public class Fatura {

    private Fatura() {}

    public static String dosyaAdi(Siparis siparis) {
        return "SGM-fatura-" + siparis.getId() + ".html";
    }

    public static String olustur(Siparis siparis) {
        StringBuilder satirlar = new StringBuilder();
        for (AltSiparis altSiparis : siparis.getAltSiparisler()) {
            for (SiparisKalemi kalem : altSiparis.getKalemler()) {
                satirlar.append(kalemSatiri(altSiparis, kalem));
            }
        }
        for (String[] satir : ucretSatirlari(siparis.getUcretler())) {
            satirlar.append(
                "<tr><td colspan='4'>" + satir[0] + "</td><td class='s'>" + satir[1] + "</td></tr>"
            );
        }
        return (
            "<!DOCTYPE html><html lang='tr'><head><meta charset='utf-8'><title>Fatura " +
            siparis.getId() +
            "</title><style>" +
            "body{margin:0;color:#10233f;font:15px/1.5 Arial,sans-serif}" +
            ".f{max-width:760px;margin:0 auto;padding:32px 24px}" +
            ".u{display:flex;justify-content:space-between;gap:24px;border-bottom:4px solid #f13a42;padding-bottom:16px}" +
            "h1{margin:0;font-size:30px;color:#0b79bf}table{width:100%;border-collapse:collapse;margin:24px 0}" +
            "th,td{text-align:left;padding:8px 10px 8px 0;border-bottom:1px solid #dcd8de}" +
            "th{border-bottom:2px solid #10233f}.s{text-align:right}.t td{font-weight:bold;font-size:18px;border:0}" +
            ".n{border:1px solid #10233f;padding:10px 12px}" +
            "</style></head><body><div class='f'><div class='u'><div><h1>SGM</h1>Çok satıcılı alışveriş sitesi</div>" +
            "<div class='s'><strong>Fatura no: SGM-" +
            siparis.getId() +
            "</strong><br>" +
            siparis.getTarih() +
            "</div></div><p><strong>Alıcı</strong><br>" +
            guvenli(siparis.getMusteri().getAd()) +
            "<br>" +
            guvenli(siparis.getAdres()) +
            "</p><p><strong>Ödeme</strong><br>" +
            guvenli(siparis.getOdeme().getAd()) +
            "</p><table><tr><th>Ürün</th><th>Mağaza</th><th class='s'>Adet</th><th class='s'>Birim fiyat</th>" +
            "<th class='s'>Tutar</th></tr>" +
            satirlar +
            "<tr class='t'><td colspan='4'>Toplam</td><td class='s'>" +
            para(siparis.getToplam()) +
            "</td></tr></table><p class='n'>Bu belge bir öğrenci projesinin demo çıktısıdır. " +
            "Mali değeri yoktur, gerçek fatura yerine geçmez.</p></div></body></html>"
        );
    }

    private static String kalemSatiri(AltSiparis altSiparis, SiparisKalemi kalem) {
        return (
            "<tr><td>" +
            guvenli(kalem.getIlan().getUrun().getAd()) +
            "</td><td>" +
            guvenli(altSiparis.getSatici().getMagazaAdi()) +
            "</td><td class='s'>" +
            kalem.getAdet() +
            "</td><td class='s'>" +
            para(kalem.getTutar() / kalem.getAdet()) +
            "</td><td class='s'>" +
            para(kalem.getTutar()) +
            "</td></tr>"
        );
    }
}
