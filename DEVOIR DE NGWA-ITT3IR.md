

Réponses — SpamGuard, partie finale (API hébergée)

Binôme :



JIOFACK FOLEFACK RICK (IR)

NGWA KEM JEREMY BAPTISTE DARREN (IR)

Branche de travail : feature/api-hebergee



Partie A — Explorer l'API avant de coder



1\. Adresse et documentation :

&#x20; L'API est hébergée à l'adresse https://spamguard.sikapal.org.



&#x20; La documentation interactive est à https://spamguard.sikapal.org/docs. Le schéma OpenAPI est à https://spamguard.sikapal.org/openapi.json.



&#x20; Nous avons testé chaque route dans la page /docs, puis avec curl, avant d'écrire la moindre ligne de code Android.





2\. Les routes, une par une :



&#x20;  a) GET /api/sante

Cette route sert à savoir si le serveur est vivant.



Corps envoyé : aucun.

Code HTTP reçu : 200.

Réponse : {"statut":"ok"}.

Lecture : le serveur répond, le champ statut vaut ok. C'est ce test que l'app utilise pour la pastille verte ou rouge.





&#x20; b) GET /api/modele

Cette route donne les informations du modèle de machine learning.



Corps envoyé : aucun.

Code HTTP reçu : 200.

Réponse : {"algorithme":"Naive Bayes","exactitude":0.9874,"precision\_spam":0.9927,"rappel\_spam":0.9128,"f1\_spam":0.951,"nb\_entrainement":4459,"nb\_test":1115,"date\_entrainement":"2026-11-11 19:17"}.

Lecture : le modèle est un Naive Bayes, entraîné sur 4459 SMS et testé sur 1115 SMS. L'exactitude est de 98,74 %. L'écran « À propos du modèle » affiche ces valeurs.



&#x20; c) POST /api/analyser, cas normal

Cette route analyse un SMS.



Corps envoyé : {"texte":"FELICITATIONS! Votre numero a ete tire au sort. Vous avez gagne 1.000.000 FCFA. Appelez le 699000000 maintenant pour reclamer votre prix."}

Code HTTP reçu : 200.

Réponse : {"spam":true,"label":"spam","probabilite\_spam":0.9094}.

Lecture : le serveur classe ce texte comme une arnaque, avec une probabilité de 90,94 %. L'app affiche alors la carte rouge « Arnaque probable ».

&#x20; 

&#x20; d) POST /api/analyser, texte vide

Nous avons aussi testé le cas d'erreur.



Corps envoyé : {"texte":""}.

Code HTTP reçu : 422.

Réponse : {"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}.

Lecture : le serveur refuse un texte vide. Un texte fait seulement d'espaces (" ") donne le même code et le même message.



&#x20; e) Trois autres essais sur /api/analyser

Nous avons envoyé trois textes pour vérifier que le modèle trie bien les messages.



Bonjour, la reunion est reportee a demain 9h. donne {"spam":false,"label":"ham","probabilite\_spam":0.0225}. Le message est normal.

URGENT: votre compte Mobile Money est suspendu. Envoyez votre code PIN au 690000000 pour reactiver. donne {"spam":true,"label":"spam","probabilite\_spam":0.8822}. C'est une arnaque.

Votre colis est bloque a la douane. Payez 5000 FCFA sur http://mtn-colis.cm pour le recevoir. donne {"spam":true,"label":"spam","probabilite\_spam":0.9315}. C'est une arnaque.







3\. Les fichiers Android qui correspondent à ces routes 

L'interface Java qui décrit les appels est network/ApiService.java. Elle contient trois méthodes: 



* @GET("api/sante") Call<EtatServeur> sante();
* @GET("api/modele") Call<InfosModele> infosModele();
* @POST("api/analyser") Call<ReponseAnalyse> analyser(@Body RequeteAnalyse requete);



Les classes Java qui reçoivent les réponses sont dans le dossier model :



* model/EtatServeur.java correspond à la réponse de /api/sante. Il a un champ statut.
* model/InfosModele.java correspond à la réponse de /api/modele.
* model/ReponseAnalyse.java correspond à la réponse de /api/analyser. Il a trois champs : spam, label et probabiliteSpam.
* model/RequeteAnalyse.java correspond au corps envoyé à /api/analyser. Il a un champ texte.













Partie B — Faire pointer l'app vers le serveur



1\. La seule ligne modifiée

Tout l'appel réseau passe par une seule classe : network/RetrofitClient.java. Nous avons changé une seule ligne :



// Avant : API locale, avec adb reverse

private static final String BASE\_URL = "http://127.0.0.1:8000/";



// Après : API hébergée

private static final String BASE\_URL = "https://spamguard.sikapal.org/";





2\. Pourquoi le / final est obligatoire



Si on écrit "https://spamguard.sikapal.org" sans le / final, Retrofit lève une IllegalArgumentException au démarrage, avec le message baseUrl must end in /. L'app plante donc avant le premier appel. Avec le /, Retrofit colle api/sante derrière l'adresse et obtient https://spamguard.sikapal.org/api/sante.





3\. Ce que nous avons retiré



Le serveur hébergé utilise HTTPS. La configuration prévue pour le HTTP local ne sert donc plus. Nous avons retiré trois choses :

* Dans AndroidManifest.xml, l'attribut android:networkSecurityConfig="@xml/network\_security\_config".
* Dans AndroidManifest.xml, l'attribut android:usesCleartextTraffic="true".
* Le fichier res/xml/network\_security\_config.xml, qui autorisait le trafic en clair.





Nous gardons la permission Internet, indispensable :

<uses-permission android:name="android.permission.INTERNET" />





4\. Installation sur le vrai téléphone

adb uninstall com.supptic.spamguard

adb install -r app/build/outputs/apk/debug/app-debug.apk





5\. Analyse de l'exemple d'arnaque

Nous avons collé le texte « FELICITATIONS! Votre numero a ete tire au sort. Vous avez gagne 1.000.000 FCFA… » dans l'app installée sur le téléphone. Le serveur a répondu spam: true avec une probabilité de 0,9094. La carte rouge « Arnaque probable » s'est affichée.



6\. Icône de l'APK

L'icône est présente dans res/mipmap-\* et référencée par android:icon="@mipmap/ic\_launcher" dans le Manifest. Elle s'affiche donc sur l'écran d'accueil du téléphone.









Partie C — Comprendre les erreurs réseau



1\. Le code de onFailure

Dans data/AnalyseRepository.java, la méthode onFailure affiche le nom de l'exception et son message, et écrit aussi une trace dans Logcat :



@Override

public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {

&#x20;   // Partie D : nom de l'exception + message, et trace dans Logcat

&#x20;   String message = t.getClass().getSimpleName() + " : " + t.getMessage();

&#x20;   Log.e(TAG, "Échec de l'appel " + call.request().url(), t);

&#x20;   rappel.surResultat(Resultat.erreur(message));

}





2\. Les cinq erreurs provoquées, une par une



Erreur 1 — le téléphone est en mode avion.

* Méthode appelée : onFailure.
* Message obtenu : UnknownHostException : Unable to resolve host "spamguard.sikapal.org": No address associated with hostname.
* Explication : sans réseau, le DNS ne peut pas traduire le nom du serveur en adresse IP. La requête ne part donc jamais.





Erreur 2 — faute de frappe dans le nom de domaine.

Nous avons écrit spamguard.sikapal.orgg à la place de spamguard.sikapal.org.



* Méthode appelée : onFailure.
* Message obtenu : UnknownHostException : Unable to resolve host "spamguard.sikapal.orgg": No address associated with hostname.
* Explication : ce nom n'existe pas dans le DNS. Aucun serveur ne peut donc être joint.





Erreur 3 — adresse en http:// au lieu de https://.



* Méthode appelée : onFailure.
* Message obtenu : IOException : Cleartext HTTP traffic to spamguard.sikapal.org not permitted.
* Explication : Android bloque le HTTP en clair depuis Android 9, et nous avons retiré la configuration qui l'autorisait.





Erreur 4 — chemin erroné dans ApiService.

Nous avons écrit api/sant au lieu de api/sante



* Méthode appelée : onResponse.
* Code reçu : 404, avec le corps {"detail":"Not Found"}. L'app affiche Erreur 404.
* Explication : le serveur répond que la route demandée n'existe pas. La communication a bien eu lieu.





Erreur 5 — texte composé uniquement d'espaces.



* Méthode appelée : onResponse.
* Code reçu : 422, avec le corps {"status":422,"message":"Le texte doit contenir entre 1 et 1000 caractères."}. L'app affiche le message du serveur.
* Explication : le serveur vérifie le corps de la requête et refuse un texte vide. C'est une réponse HTTP normale, pas une panne réseau.





3\. La différence entre onFailure et une réponse 404 ou 422



onFailure veut dire que la requête n'a jamais abouti. Aucune réponse HTTP n'est arrivée. Les causes sont un problème de transport : pas de réseau, nom introuvable, certificat refusé, délai dépassé.



Une réponse 404 ou 422 arrive dans onResponse. Le serveur a bien reçu la requête et a répondu. Le code HTTP indique seulement que la demande était mauvaise : route inconnue ou données invalides. Il faut donc lire response.code() et le corps de la réponse.



En résumé : onFailure est un problème de transport, onResponse est un problème de contenu. Dans AnalyseRepository.executer(...), les deux cas produisent un Resultat.erreur(...), mais seul onFailure contient le nom de l'exception Java.





