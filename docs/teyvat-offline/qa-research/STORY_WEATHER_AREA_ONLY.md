# Story phase 1 — area-only quest weather / gadget olmayan görev havası

**Status: candidate, actual resource-shaped source regression PASS; actual game-client presentation and full Story Walk after patch pending.** Baseline 7e7c2f4e77f041f3d554a6ede55d79d0f0b01488. Candidate source chain ends 6016c03e98eca2579a06d991fe1f8f6583aac01b. Separate experimental branch; no live save/installation changed by this investigation.

## Türkçe

### Gerçek test ve kaynak kanıtı

Önceki ayrı Story Walk gerçekleşen sunucu uyarısı (gerçek istemci görüntü kanıtı değil):

- [quest-weather] unknown weather area/gadget 2006 in sub=2101001
- [quest-weather] unknown weather area/gadget 2009 in sub=2101001

Yetkili yerel 6adf030 kaynak paketi üzerinde ana görevin salt okunur dar alan gözlemi; paket bu araştırma bulutuna aktarılmadı, hikâye diyalogu/sahne içeriği kullanılmadı:

| Alan | areaID / weatherAreaId | sceneID | gadgetID | defaultClimate | profileName | isUseDefault / isDefaultValid |
|---|---|---|---|---|---|---|
| 2006 | 2006 / 2006 | 3 | yok (Java int varsayılanı 0) | CLIMATE_MIST | mevcut | true / true |
| 2009 | 2009 / 2009 | 3 | yok (0) | CLIMATE_MIST | mevcut | belirtilmemiş / belirtilmemiş |

WeatherExcelConfigData.json 1.981 satır: bu ID alanlarında başka eşleşme yok. scene3_weather_areas.json 348 kayıt: exact area_id 2009 var; 2006 yok (ham metin içindeki 2006 sadece koordinat). BinOutput/Quest/21010.json sub 2101001 finishExec sırası: QUEST_EXEC_SET_WEATHER_GADGET ["2006","0"], QUEST_EXEC_SET_WEATHER_GADGET ["2009","1"]. Dolayısıyla bunlar fixture'da eksik ID değil, mevcut açık area/profile iken gadgetID'si olmayan satırlar. Gerçek istemci bu area/climate değişimini hangi görsel etkilerle gösteriyor henüz doğrulanmadı.

- [ExecSetWeatherGadget.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/exec/ExecSetWeatherGadget.java#L45-L78) hem null satırı hem 0 gadget'ı aynı uyarıyla reddeder; bu yüzden iki gerçek finish action false. Ancak [GameQuest.executeActions](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/GameQuest.java#L404-L410) exec sonuç değerini görev tamamlanma koşulu olarak kullanmaz. Bunları doğrudan görev ilerleme engeli olarak gösterme; ortam mekanizması reddi olduğu kanıtlıdır.
- [WeatherData.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/data/excels/world/WeatherData.java) getId() -> areaID. climate, scene, profile ve gadget ayrı alanlardır. [Player.setWeather](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L689-L704) areaID ile defaultClimate'ı okur.
- [PacketSceneAreaWeatherNotify.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/server/packet/send/PacketSceneAreaWeatherNotify.java#L20-L36) areaID/climate alanlarını her durumda, gadgetID'yi yalnız pozitif ise gönderir. [Proto](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/proto/SceneAreaWeatherNotify.proto) ayrı alanları doğrular. Bu path area-only bildirime zaten açık; hayali gadget eklemek gerekmez.
- [QuestWeatherRestore.java](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/QuestWeatherRestore.java#L25-L45) aktif görevde begin-on/finish-off eşleşmelerini seçerken aynı gadget>0 filtresini kullanır. Direct exec genişletilecekse aynı doğrulanmış tanımlar restore sırasında da tutarlı değerlendirilmeli. Finish-only action'ın yeniden girişte replay edilmemesi mevcut bilinçli korumadır; bu candidate bunu değiştirmez.

### Aday

QuestWeatherAreaSupport.hasDefinition gerçek pozitif gadget path'i korur; gadget==0 için **pozitif sceneID, gerçek ve CLIMATE_NONE olmayan defaultClimate, nonblank profileName** zorunlu. Bu tanımı hem ExecSetWeatherGadget hem eşleşen QuestWeatherRestore seçimi kullanır. ID listesi hardcode değil; negatif gadget, null climate/profile, boş scene ve bilinmeyen alan reddedilir. Aktivasyon owning scene'de kalır, cleanup mevcut seçimi doğru sıfırlar. Packet formatı/opcode değişmez. 2009'a uydurma gadget atanmıyor. Başka bölgelerin weather data profili veya hikâye kaynakları değiştirilmedi.

### Gerçek çalıştırma ve ölçüm

Dot bulutu, Java 21 compiler modülü. Actual full ExecSetWeatherGadget, QuestWeatherRestore ve PacketSceneAreaWeatherNotify kaynakları explicit küçük dış bağımlılık doubles ile derlendi; actual protobuf ve gerçek Player entegrasyonu değil. Sentetik map 2006/2009 için doğrulanmış alan şekli ve sahte profile etiketleri kullanır; gerçek weather profile dizeleri/asset kopyalanmadı. Source-contract runner bağımsız ve tekrar üretilebilir.

- Baseline **13/17 PASS, 4 FAIL**: gözlenen 2006 off / 2009 on çifti false/false; cross-scene area-only cleanup; aktif eşleşen begin/finish recovery; competing area-only+gadget beklenmeyen tek kazanan.
- Aday **17/17 PASS**. Finish çifti son weatherAreaId=2009, climate=6 (MIST), gadget=0. Güncellenen path olumlu.
- 13 kontrol iki koşuda da değişmedi: foreign scene activation, unknown/incomplete/negative/scene0, genuine gadget aktivasyonu + cleanup, finish-only one-shot restore edilmez, malformed restore, genuine gadget restore ve cross-scene packet leakage önlenmesi.
- Süre: baseline 2.462 s; aday 1.252 s (tek source compile/test koşusu, oyun performansı değil).

[Ham test logu](story-weather-area-contract.log). Daha sonra actual bağımlılıklar üzerinde source/JUnit ve aynı izole Story Walk tekrarına geçilebilir. Yeni QuestWeatherAreaOnlyTest.java dört JUnit vakası hazır; **bu bulut çalışmasında henüz real-dependency JUnit çalıştırılmadı**.

Tekrar çalıştırma (baseline source dizinini Git'ten çıkar ve script'e ver):
```bash
python3 tools/qa/weather_area_contract.py src/main/java
```
Baseline aynı script ile base source root üzerinde 1, aday 0 exit vermeli. Bu test manager, restore ve packet builder çağrılarını gerçek kaynak kodu üzerinden sınar; test doubles wire encoding/oyun görsel efektini ölçmez. Story Walk sonrası aynı gerçek uyarının kalkması, sahne/quest ilerlemesi ve beklenen alan geçişi izlenmeli; actual client kısa testinde weather görünümü gerekir. Kaynak şekline uygun eksik mekanizma düzeltmesi adayıdır, full story veya client desteği iddiası değildir.

## English

Observed real Story Walk warnings for subquest 2101001 rejected area IDs 2006 and 2009. The root's narrow local resource inspection (authorized 6adf030 pack, not copied) establishes rows exist: WeatherExcel scene=3, gadgetID absent/default 0, explicit CLIMATE_MIST and nonblank profile present in both. 2006 default-valid/use-default true; 2009 those flags absent. Scene3 area outline has the exact ID 2009 only. The exact finish actions are SET_WEATHER_GADGET ["2006","0"] then ["2009","1"]. This is not a missing fixture ID. Neither the rendered effect nor a quest progression blockage was proven.

Pinned [ExecSetWeatherGadget](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/exec/ExecSetWeatherGadget.java#L45-L78) rejects known zero-gadget and missing rows identically. [WeatherData](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/data/excels/world/WeatherData.java) stores area ID, independent gadget/scene/profile/default climate. [Player.setWeather](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/player/Player.java#L689-L704) selects actual climate; [packet implementation](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/server/packet/send/PacketSceneAreaWeatherNotify.java#L20-L36) already transmits area/climate and adds the gadget field only when positive. [GameQuest.executeActions](https://github.com/RamazanGevrek-Ybs/Teyvat-Offline/blob/7e7c2f4e77f041f3d554a6ede55d79d0f0b01488/src/main/java/emu/grasscutter/game/quest/GameQuest.java#L404-L410) does not gate quest completion on exec return. Therefore this is a demonstrated rejected environment mechanic, not proof of a progression blocker or harmless visual-only effect.

The candidate reuses this existing packet path; no fabricated gadget, packet ID or climate. Existing positive gadget behavior is retained; a zero-gadget known row qualifies only with positive scene, explicit non-NONE climate and nonblank profile. Both direct execution and paired active-quest restore share the same criterion, so conflicting active definitions still fail closed and finish-only one-shot actions are not replayed. No hardcoded area IDs or resource changes.

Actual cloud Java compilation exercised the complete exact three source files with explicit isolated dependency doubles. The synthetic map uses observed area shape, not asset data or real profile strings. Baseline **13/17 PASS, 4 FAIL**; candidate **17/17 PASS**. The observed finish pair went from false/false to true/true with area 2009/climate 6/gadget 0; the remaining red cases were cross-scene late cleanup, paired restore and ambiguous competing active definitions. Thirteen controls retained behavior. Single compile/run timings 2.462/1.252 s are not game performance. [Raw evidence](story-weather-area-contract.log). The four actual-dependency JUnit cases were prepared separately, not run in this isolated cloud run.

Next: compile with real application dependencies and replay the same isolated Story Walk (not simultaneously with live play); ensure warning disappears without gameplay progression regression. Confirm visible effect in a short authorized client test. This work did not change live client/server/save or transfer game assets; no paid resources or Colab.
