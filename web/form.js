document.querySelectorAll("input[name=adet]").forEach(function (alan) {
  alan.addEventListener("invalid", function () {
    alan.setCustomValidity("Adet 1 ile " + alan.max + " arasında olmalı.");
  });
  alan.addEventListener("input", function () {
    alan.setCustomValidity("");
  });
});
document.querySelectorAll("input[name=numara]").forEach(function (alan) {
  alan.addEventListener("input", function () {
    alan.value = alan.value
      .replace(/\D/g, "")
      .slice(0, 16)
      .replace(/(.{4})(?=.)/g, "$1 ");
  });
});
document.querySelectorAll("input[name=skt]").forEach(function (alan) {
  alan.addEventListener("input", function () {
    alan.value = alan.value
      .replace(/\D/g, "")
      .slice(0, 4)
      .replace(/^(..)(?=.)/, "$1/");
  });
});
var odeme = document.querySelector("#odeme");
if (odeme) {
  var ayarla = function () {
    var kartla = odeme.querySelector("[name=yontem][value=KART]").checked;
    var yeni = odeme.querySelector("[name=kart][value=YENI]");
    odeme.querySelectorAll("[name=kart]").forEach(function (a) {
      a.required = kartla;
    });
    odeme.querySelectorAll(".yeni-kart input").forEach(function (a) {
      a.required = kartla && yeni.checked;
    });
  };
  odeme.addEventListener("change", ayarla);
  ayarla();
}
document.querySelectorAll("form[data-onay]").forEach(function (form) {
  form.addEventListener("submit", function (olay) {
    if (!confirm(form.dataset.onay)) olay.preventDefault();
  });
});
document.addEventListener("click", function (olay) {
  var menu = document.querySelector(".hesap[open]");
  if (menu && !menu.contains(olay.target)) menu.open = false;
});

document.querySelectorAll("[data-yansit]").forEach(function (hedef) {
  var alanlar = hedef.dataset.yansit.split(" ").map(function (ad) {
    return document.querySelector("[name=" + ad + "]");
  });
  var yansit = function () {
    var metin = alanlar
      .map(function (alan) {
        return alan.value.trim();
      })
      .join(" ")
      .trim();
    hedef.textContent = metin || hedef.dataset.bos;
  };
  alanlar.forEach(function (alan) {
    alan.addEventListener("input", yansit);
  });
  yansit();
});

var sifre = document.querySelector("[name=sifre]");
var sifreTekrar = document.querySelector("[name=sifreTekrar]");
if (sifreTekrar) {
  var karsilastir = function () {
    var farkli = sifreTekrar.value && sifre.value !== sifreTekrar.value;
    sifreTekrar.setCustomValidity(farkli ? "Şifreler aynı değil." : "");
  };
  sifre.addEventListener("input", karsilastir);
  sifreTekrar.addEventListener("input", karsilastir);
}

document
  .querySelectorAll(".sade input[type=password]")
  .forEach(function (alan) {
    var kutu = document.createElement("span");
    var dugme = document.createElement("button");
    kutu.className = "sifre-kutusu";
    dugme.className = "goster";
    dugme.type = "button";
    dugme.textContent = "Göster";
    alan.replaceWith(kutu);
    kutu.append(alan, dugme);
    dugme.addEventListener("click", function () {
      var gizli = alan.type === "password";
      alan.type = gizli ? "text" : "password";
      dugme.textContent = gizli ? "Gizle" : "Göster";
    });
  });

document.querySelectorAll(".kod-alani").forEach(function (alan) {
  alan.addEventListener("input", function () {
    alan.value = alan.value.replace(/\D/g, "").slice(0, 6);
  });
});

var gonderim = document.querySelector("[data-gonderim=bekliyor]");
if (gonderim) {
  var sonucuSor = function () {
    fetch(location.pathname)
      .then(function (cevap) {
        return cevap.text();
      })
      .then(function (html) {
        var yeni = new DOMParser()
          .parseFromString(html, "text/html")
          .querySelector("[data-gonderim]");
        if (!yeni) return;
        gonderim.innerHTML = yeni.innerHTML;
        if (yeni.dataset.gonderim === "bekliyor") setTimeout(sonucuSor, 1000);
      })
      .catch(function () {});
  };
  setTimeout(sonucuSor, 1000);
}

document.querySelectorAll("[data-kalan]").forEach(function (alan) {
  var bitis = Date.now() + Number(alan.dataset.kalan) * 1000;
  var yaz = function () {
    var kalan = Math.max(0, Math.round((bitis - Date.now()) / 1000));
    alan.textContent =
      Math.floor(kalan / 60) + ":" + String(kalan % 60).padStart(2, "0");
  };
  yaz();
  setInterval(yaz, 1000);
});

document.querySelectorAll(".odeme-sayfasi").forEach(function (form) {
  form.addEventListener("keydown", function (olay) {
    if (olay.key !== "Enter" || olay.target.tagName !== "INPUT") return;
    olay.preventDefault();
    var kupon = olay.target.name === "kupon";
    form.querySelector(kupon ? ".kupon-alani button" : "aside > button").click();
  });
});

document.querySelectorAll("[data-bakiye]").forEach(function (form) {
  var alan = form.querySelector("[name=tutar]");
  var para = function (sayi) {
    return (
      sayi.toLocaleString("tr-TR", {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
      }) + " TL"
    );
  };
  var yaz = function () {
    var metin = alan.value.trim();
    if (metin.includes(",")) metin = metin.replace(/\./g, "").replace(",", ".");
    var tutar = Number(metin) || 0;
    var kalan = Number(form.dataset.bakiye) - tutar;
    form.querySelector("[data-cekilecek]").textContent = para(tutar);
    form.querySelector("[data-kalacak]").textContent =
      kalan < 0 ? "Bakiyen yetmiyor" : para(kalan);
  };
  alan.addEventListener("input", yaz);
  yaz();
});
