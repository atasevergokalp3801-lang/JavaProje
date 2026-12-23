// Sadece formlari kolaylastirir. Asil kontroller Java tarafinda yapilir.

// Tarayicinin "Değer ..." uyarisi yerine "Adet ..." yazsin.
document.querySelectorAll("input[name=adet]").forEach(function (alan) {
  alan.addEventListener("invalid", function () {
    alan.setCustomValidity("Adet 1 ile " + alan.max + " arasında olmalı.");
  });
  alan.addEventListener("input", function () { alan.setCustomValidity(""); });
});

// Kart numarasini dorderli gruplar, son kullanma tarihine "/" ekler.
document.querySelectorAll("input[name=numara]").forEach(function (alan) {
  alan.addEventListener("input", function () {
    alan.value = alan.value.replace(/\D/g, "").slice(0, 16).replace(/(.{4})(?=.)/g, "$1 ");
  });
});
document.querySelectorAll("input[name=skt]").forEach(function (alan) {
  alan.addEventListener("input", function () {
    alan.value = alan.value.replace(/\D/g, "").slice(0, 4).replace(/^(..)(?=.)/, "$1/");
  });
});

// Odeme ekraninda sadece gorunen alanlar zorunlu olsun.
var odeme = document.querySelector("#odeme");
if (odeme) {
  var ayarla = function () {
    var kartla = odeme.querySelector("[name=yontem][value=KART]").checked;
    var yeni = odeme.querySelector("[name=kart][value=YENI]");
    odeme.querySelectorAll("[name=kart]").forEach(function (a) { a.required = kartla; });
    odeme.querySelectorAll(".yeni-kart input").forEach(function (a) { a.required = kartla && yeni.checked; });
  };
  odeme.addEventListener("change", ayarla);
  ayarla();
}

// Silme gibi geri alinamayan islemlerde once sor.
document.querySelectorAll("form[data-onay]").forEach(function (form) {
  form.addEventListener("submit", function (olay) {
    if (!confirm(form.dataset.onay)) olay.preventDefault();
  });
});

// Hesabim menusu disariya basinca kapansin.
document.addEventListener("click", function (olay) {
  var menu = document.querySelector(".hesap[open]");
  if (menu && !menu.contains(olay.target)) menu.open = false;
});
