package com.example.world.data

import com.example.world.model.Nationality

object NationalityData {

    /**
     * Complete collection of 100 nationalities across all continents with authentic name pools.
     */
    val ALL_100_NATIONALITIES: List<Nationality> = listOf(
        // British Isles & Western Europe
        nat("ENG", "English", listOf("Harry", "Oliver", "Jack", "George", "Marcus", "Mason", "Callum", "Declan", "Liam", "Edward"), listOf("Kane", "Smith", "Taylor", "Vance", "Sterling", "Foster", "Henderson", "Walker", "Bradley", "Shaw")),
        nat("SCO", "Scottish", listOf("Callum", "Scott", "Lewis", "Finlay", "Andrew", "Ryan", "Gregor"), listOf("Robertson", "McTominay", "Tierney", "Ferguson", "Campbell", "Mackenzie")),
        nat("WAL", "Welsh", listOf("Gareth", "Aaron", "Dylan", "Owain", "Rhys", "Ellis"), listOf("Bale", "Ramsey", "Davies", "Williams", "Hughes", "Jones")),
        nat("NIR", "Northern Irish", listOf("Steven", "Conor", "Kyle", "Craig", "Jonny"), listOf("Davis", "Evans", "Dallas", "Lafferty", "Cathcart")),
        nat("IRL", "Irish", listOf("Seamus", "Evan", "Nathan", "Troy", "Josh"), listOf("Coleman", "Ferguson", "Collins", "Doherty", "Hendrick")),
        nat("FRA", "French", listOf("Kylian", "Antoine", "Aurélien", "Theo", "Jules", "Malo"), listOf("Mbappe", "Griezmann", "Tchouameni", "Hernandez", "Kounde", "Camavinga")),
        nat("GER", "German", listOf("Florian", "Jamal", "Kai", "Joshua", "Leon", "Timo"), listOf("Wirtz", "Musiala", "Havertz", "Kimmich", "Goretzka", "Werner")),
        nat("ESP", "Spanish", listOf("Rodri", "Lamine", "Pedri", "Gavi", "Dani", "Ferran"), listOf("Hernandez", "Yamal", "Gonzalez", "Torres", "Carvajal", "Ruiz")),
        nat("ITA", "Italian", listOf("Nicolo", "Federico", "Gianluigi", "Alessandro", "Sandro"), listOf("Barella", "Chiesa", "Donnarumma", "Bastoni", "Tonali")),
        nat("POR", "Portuguese", listOf("Bernardo", "Bruno", "Ruben", "Diogo", "Rafael"), listOf("Silva", "Fernandes", "Dias", "Jota", "Leao")),
        nat("NED", "Dutch", listOf("Virgil", "Frenkie", "Cody", "Nathan", "Xavi"), listOf("van Dijk", "de Jong", "Gakpo", "Ake", "Simons")),
        nat("BEL", "Belgian", listOf("Kevin", "Romelu", "Jeremy", "Amadou", "Arthur"), listOf("De Bruyne", "Lukaku", "Doku", "Onana", "Theate")),
        nat("SUI", "Swiss", listOf("Granit", "Manuel", "Breel", "Denis", "Yann"), listOf("Xhaka", "Akanji", "Embolo", "Zakaria", "Sommer")),
        nat("AUT", "Austrian", listOf("David", "Konrad", "Marcel", "Christoph", "Nicolas"), listOf("Alaba", "Laimer", "Sabitzer", "Baumgartner", "Seiwald")),

        // Scandinavia
        nat("DEN", "Danish", listOf("Christian", "Rasmus", "Pierre-Emile", "Joachim", "Andreas"), listOf("Eriksen", "Hojlund", "Hojbjerg", "Andersen", "Christensen")),
        nat("SWE", "Swedish", listOf("Alexander", "Dejan", "Victor", "Emil", "Viktor"), listOf("Isak", "Kulusevski", "Lindelof", "Forsberg", "Gyokeres")),
        nat("NOR", "Norwegian", listOf("Erling", "Martin", "Alexander", "Leo", "Kristoffer"), listOf("Haaland", "Odegaard", "Sorloth", "Ostigard", "Ajer")),
        nat("FIN", "Finnish", listOf("Teemu", "Glen", "Lukas", "Fredrik", "Joel"), listOf("Pukki", "Kamara", "Hradecky", "Jensen", "Pohjanpalo")),
        nat("ISL", "Icelandic", listOf("Gylfi", "Aron", "Hakom", "Jon", "Sverrir"), listOf("Sigurdsson", "Gunnarsson", "Haraldsson", "Thorsteinsson", "Ingason")),

        // Eastern & Central Europe
        nat("POL", "Polish", listOf("Robert", "Piotr", "Jakub", "Matty", "Kacper"), listOf("Lewandowski", "Zielinski", "Kiwior", "Cash", "Urbanski")),
        nat("CZE", "Czech", listOf("Tomas", "Patrik", "Vladimir", "Ladislav", "Adam"), listOf("Soucek", "Schick", "Coufal", "Krejci", "Hlozek")),
        nat("CRO", "Croatian", listOf("Luka", "Josko", "Mateo", "Dominik", "Andrej"), listOf("Modric", "Gvardiol", "Kovacic", "Livakovic", "Kramaric")),
        nat("SRB", "Serbian", listOf("Dusan", "Aleksandar", "Sergej", "Nikola", "Strahinja"), listOf("Vlahovic", "Mitrovic", "Milinkovic-Savic", "Milenkovic", "Pavlovic")),
        nat("UKR", "Ukrainian", listOf("Oleksandr", "Artem", "Mykhailo", "Illia", "Andriy"), listOf("Zinchenko", "Dovbyk", "Mudryk", "Zabarnyi", "Lunin")),
        nat("ROU", "Romanian", listOf("Radu", "Nicolae", "Dennis", "Ianis", "Razvan"), listOf("Dragusin", "Stanciu", "Man", "Hagi", "Marin")),
        nat("HUN", "Hungarian", listOf("Dominik", "Roland", "Milos", "Peter", "Attila"), listOf("Szoboszlai", "Sallai", "Kerkez", "Gulacsi", "Szalai")),
        nat("SVK", "Slovak", listOf("Milan", "Stanislav", "David", "Martin", "Ondrej"), listOf("Skriniar", "Lobotka", "Hancko", "Dubravka", "Duda")),
        nat("SVN", "Slovenian", listOf("Jan", "Benjamin", "Jaka", "Petar", "Andraz"), listOf("Oblak", "Sesko", "Bijol", "Stojanovic", "Sporar")),
        nat("GRE", "Greek", listOf("Kostas", "Vangelis", "Giorgos", "Anastasios", "Odysseas"), listOf("Tsimikas", "Pavlidis", "Masouras", "Bakasetas", "Vlachodimos")),
        nat("TUR", "Turkish", listOf("Hakan", "Arda", "Kenan", "Baris", "Ferdi"), listOf("Calhanoglu", "Guler", "Yildiz", "Alper Yilmaz", "Kadioglu")),
        nat("BUL", "Bulgarian", listOf("Kiril", "Ilia", "Valentin", "Filip", "Georgi"), listOf("Despodov", "Gruev", "Antov", "Krastev", "Rusev")),
        nat("ALB", "Albanian", listOf("Berat", "Kristjan", "Armando", "Elseid", "Nedim"), listOf("Djimsiti", "Asllani", "Broja", "Hysaj", "Bajrami")),
        nat("BIH", "Bosnian", listOf("Edin", "Miralem", "Sead", "Amar", "Ermedin"), listOf("Dzeko", "Pjanic", "Kolasinac", "Dedic", "Demirovic")),
        nat("MKD", "Macedonian", listOf("Eljif", "Enis", "Stole", "Bojan", "Ezgjan"), listOf("Elmas", "Bardhi", "Dimitrievski", "Miovski", "Alioski")),
        nat("MNE", "Montenegrin", listOf("Stefan", "Stevan", "Adam", "Marko", "Nikola"), listOf("Savic", "Jovetic", "Marusic", "Jankovic", "Krstovic")),
        nat("GEO", "Georgian", listOf("Khvicha", "Giorgi", "Zuriko", "Otar", "Georges"), listOf("Kvaratskhelia", "Mamardashvili", "Davitashvili", "Kakabadze", "Mikautadze")),
        nat("ARM", "Armenian", listOf("Henrikh", "Eduard", "Lucas", "Vahan", "Grant-Leon"), listOf("Mkhitaryan", "Spertsyan", "Zelarrayan", "Bichakhchyan", "Ranos")),
        nat("ISR", "Israeli", listOf("Manor", "Oscar", "Eran", "Dor", "Daniel"), listOf("Solomon", "Gloukh", "Zahavi", "Peretz", "Peretz")),
        nat("CYP", "Cypriot", listOf("Pieros", "Ioannis", "Charalampos", "Kostas", "Nikolas"), listOf("Sotiriou", "Pittas", "Charalampous", "Laifis", "Ioannou")),

        // South America
        nat("BRA", "Brazilian", listOf("Vinicius", "Rodrygo", "Gabriel", "Bruno", "Lucas", "Endrick"), listOf("Junior", "Goes", "Martinelli", "Guimaraes", "Paqueta", "Felipe")),
        nat("ARG", "Argentine", listOf("Lionel", "Julian", "Lautaro", "Alexis", "Enzo", "Cristian"), listOf("Messi", "Alvarez", "Martinez", "Mac Allister", "Fernandez", "Romero")),
        nat("URU", "Uruguayan", listOf("Federico", "Darwin", "Ronald", "Manuel", "Rodrigo"), listOf("Valverde", "Nunez", "Araujo", "Ugarte", "Bentancur")),
        nat("COL", "Colombian", listOf("Luis", "James", "Jhon", "Jefferson", "Daniel"), listOf("Diaz", "Rodriguez", "Duran", "Lerma", "Munoz")),
        nat("CHI", "Chilean", listOf("Alexis", "Ben", "Marcelino", "Erick", "Paulo"), listOf("Sanchez", "Brereton Diaz", "Nunez", "Pulgar", "Diaz")),
        nat("PAR", "Paraguayan", listOf("Miguel", "Julio", "Omar", "Mathias", "Gustavo"), listOf("Almiron", "Enciso", "Alderete", "Villasanti", "Gomez")),
        nat("ECU", "Ecuadorian", listOf("Moises", "Piero", "Enner", "Pervis", "Willian"), listOf("Caicedo", "Hincapie", "Valencia", "Estupinan", "Pacho")),
        nat("PER", "Peruvian", listOf("Paolo", "Renato", "Gianluca", "Luis", "Pedro"), listOf("Guerrero", "Tapia", "Lapadula", "Advincula", "Gallese")),
        nat("VEN", "Venezuelan", listOf("Salomon", "Yangel", "Yeferson", "Jon", "Darwin"), listOf("Rondon", "Herrera", "Soteldo", "Aramburu", "Machis")),
        nat("BOL", "Bolivian", listOf("Marcelo", "Ramiro", "Boris", "Roberto", "Miguel"), listOf("Moreno", "Vaca", "Cespedes", "Fernandez", "Terceros")),

        // North & Central America
        nat("USA", "American", listOf("Christian", "Weston", "Tyler", "Folarin", "Antonee"), listOf("Pulisic", "McKennie", "Adams", "Balogun", "Robinson")),
        nat("MEX", "Mexican", listOf("Edson", "Santiago", "Hirving", "Johan", "Cesar"), listOf("Alvarez", "Gimenez", "Lozano", "Vasquez", "Montes")),
        nat("CAN", "Canadian", listOf("Alphonso", "Jonathan", "Stephen", "Tajon", "Ismael"), listOf("Davies", "David", "Eustaquio", "Buchanan", "Kone")),
        nat("JAM", "Jamaican", listOf("Leon", "Michail", "Bobby", "Ethan", "Demarai"), listOf("Bailey", "Antonio", "Decordova-Reid", "Pinnock", "Gray")),
        nat("CRC", "Costa Rican", listOf("Keylor", "Joel", "Manfred", "Francisco", "Juan"), listOf("Navas", "Campbell", "Ugalde", "Calvo", "Vargas")),
        nat("HON", "Honduran", listOf("Anthony", "Luis", "Deybi", "Kervin", "Andy"), listOf("Lozano", "Palma", "Flores", "Arriaga", "Najar")),
        nat("PAN", "Panamanian", listOf("Adalberto", "Michael", "Jose", "Edgar", "Anibal"), listOf("Carrasquilla", "Murillo", "Cordoba", "Barcenas", "Godoy")),
        nat("TRI", "Trinidadian", listOf("Levi", "Kevin", "Joevin", "Aubrey", "Neveal"), listOf("Garcia", "Molino", "Jones", "David", "Hackshaw")),
        nat("HAI", "Haitian", listOf("Frantzdy", "Duckens", "Carlens", "Danley", "Ricardo"), listOf("Pierrot", "Nazon", "Arcus", "Jean Jacques", "Ade")),
        nat("SLV", "Salvadoran", listOf("Jairo", "Alex", "Bryan", "Nelson", "Christian"), listOf("Henriquez", "Roldan", "Tamacas", "Bonilla", "Martinez")),

        // Africa
        nat("NGA", "Nigerian", listOf("Victor", "Ademola", "Alex", "Samuel", "Wilfred"), listOf("Osimhen", "Lookman", "Iwobi", "Chukwueze", "Ndidi")),
        nat("SEN", "Senegalese", listOf("Sadio", "Nicolas", "Kalidou", "Pape", "Ismaila"), listOf("Mane", "Jackson", "Koulibaly", "Matar Sarr", "Sarr")),
        nat("EGY", "Egyptian", listOf("Mohamed", "Omar", "Trezeguet", "Mostafa", "Ahmed"), listOf("Salah", "Marmoush", "Hassan", "Mohamed", "Hegazi")),
        nat("MAR", "Moroccan", listOf("Achraf", "Hakim", "Brahim", "Sofyan", "Youssef"), listOf("Hakimi", "Ziyech", "Diaz", "Amrabat", "En-Nesyri")),
        nat("ALG", "Algerian", listOf("Riyad", "Ismael", "Rayan", "Amine", "Said"), listOf("Mahrez", "Bennacer", "Ait-Nouri", "Gouiri", "Benrahma")),
        nat("GHA", "Ghanaian", listOf("Mohammed", "Thomas", "Inaki", "Antoine", "Jordan"), listOf("Kudus", "Partey", "Williams", "Semenyo", "Ayew")),
        nat("CIV", "Ivorian", listOf("Franck", "Sebastien", "Simon", "Oumar", "Willy"), listOf("Kessie", "Haller", "Adingra", "Diakite", "Boly")),
        nat("CMR", "Cameroonian", listOf("Andre", "Bryan", "Vincent", "Frank", "Andre-Frank"), listOf("Onana", "Mbeumo", "Aboubakar", "Magri", "Zambo Anguissa")),
        nat("MLI", "Malian", listOf("Yves", "Amadou", "Cheick", "El Bilal", "Hamari"), listOf("Bissouma", "Haidara", "Doucoure", "Toure", "Traore")),
        nat("TUN", "Tunisian", listOf("Ellyes", "Hannibal", "Youssef", "Aissa", "Montassar"), listOf("Skhiri", "Mejbri", "Msakni", "Laidouni", "Talbi")),
        nat("COD", "Congolese", listOf("Yoane", "Chancel", "Samuel", "Arthur", "Gael"), listOf("Wissa", "Mbemba", "Moutoussamy", "Masuaku", "Kakuta")),
        nat("BFA", "Burkinabe", listOf("Edmond", "Bertrand", "Dango", "Issa", "Hassane"), listOf("Tapsoba", "Traore", "Ouattara", "Kabore", "Bande")),
        nat("GUI", "Guinean", listOf("Serhou", "Naby", "Mohamed", "Aguibou", "Ilaix"), listOf("Guirassy", "Keita", "Bayo", "Camara", "Moriba")),
        nat("RSA", "South African", listOf("Percy", "Lyle", "Teboho", "Ronwen", "Grant"), listOf("Tau", "Foster", "Mokoena", "Williams", "Kekana")),
        nat("ZAM", "Zambian", listOf("Patson", "Fashion", "Kings", "Lameck", "Stoppila"), listOf("Daka", "Sakala", "Kangwa", "Banda", "Sunzu")),
        nat("GAB", "Gabonese", listOf("Pierre-Emerick", "Mario", "Denis", "Aaron", "Jim"), listOf("Aubameyang", "Lemina", "Bouanga", "Appindangoye", "Allevinah")),
        nat("ANG", "Angolan", listOf("Zito", "Gelson", "Fredy", "Show", "Kialonda"), listOf("Luvumbo", "Dala", "Ribeiro", "Cafumana", "Gaspar")),
        nat("CPV", "Cape Verdean", listOf("Ryan", "Jovane", "Bebe", "Logan", "Kevin"), listOf("Mendes", "Cabral", "Correia", "Costa", "Pina")),
        nat("GAM", "Gambian", listOf("Musa", "Yankuba", "Ebrima", "Assan", "Omar"), listOf("Barrow", "Minteh", "Colley", "Ceesay", "Colley")),
        nat("ZIM", "Zimbabwean", listOf("Marvelous", "Tino", "Marshall", "Jordan", "Divine"), listOf("Nakamba", "Kadewere", "Munetsi", "Zemura", "Lunga")),

        // Asia & Middle East
        nat("JPN", "Japanese", listOf("Kaoru", "Takefusa", "Wataru", "Daichi", "Takehiro"), listOf("Mitoma", "Kubo", "Endo", "Kamada", "Tomiyasu")),
        nat("KOR", "South Korean", listOf("Heung-min", "Kang-in", "Min-jae", "Hee-chan", "In-beom"), listOf("Son", "Lee", "Kim", "Hwang", "Hwang")),
        nat("AUS", "Australian", listOf("Harry", "Mathew", "Jackson", "Nestory", "Riley"), listOf("Souttar", "Ryan", "Irvine", "Irankunda", "McGree")),
        nat("IRN", "Iranian", listOf("Mehdi", "Sardar", "Alireza", "Saman", "Milad"), listOf("Taremi", "Azmoun", "Jahanbakhsh", "Ghoddos", "Mohammadi")),
        nat("KSA", "Saudi", listOf("Salem", "Firas", "Saud", "Sultan", "Ali"), listOf("Al-Dawsari", "Al-Buraikan", "Abdulhamid", "Al-Ghannam", "Al-Bulayhi")),
        nat("UZB", "Uzbek", listOf("Eldor", "Abbosbek", "Oston", "Husniddin", "Jaloliddin"), listOf("Shomurodov", "Fayzullaev", "Urunov", "Aliqulov", "Masharipov")),
        nat("QAT", "Qatari", listOf("Akram", "Almoez", "Hassan", "Bassam", "Pedro"), listOf("Afif", "Ali", "Al-Haydos", "Al-Rawi", "Miguel")),
        nat("UAE", "Emirati", listOf("Ali", "Fabio", "Harib", "Tahnoon", "Caio"), listOf("Mabkhout", "Lima", "Abdalla", "Al-Zaabi", "Canedo")),
        nat("IRQ", "Iraqi", listOf("Aymen", "Zidane", "Ali", "Mohanad", "Osama"), listOf("Hussein", "Iqbal", "Jasim", "Ali", "Rashid")),
        nat("JOR", "Jordanian", listOf("Mousa", "Yazan", "Ali", "Ehsan", "Nour"), listOf("Al-Tamari", "Al-Naimat", "Olwan", "Haddad", "Al-Rawabdeh")),
        nat("CHN", "Chinese", listOf("Wu", "Zhang", "Wei", "Jiang", "Wang"), listOf("Lei", "Yuning", "Shihao", "Guangtai", "Dalei")),
        nat("IND", "Indian", listOf("Sunil", "Lallianzuala", "Sahal", "Anirudh", "Gurpreet"), listOf("Chhetri", "Chhangte", "Samad", "Thapa", "Sandhu")),
        nat("THA", "Thai", listOf("Chanathip", "Supachok", "Theerathon", "Suphanat", "Teerasil"), listOf("Songkrasin", "Sarachat", "Bunmathan", "Mueanta", "Dangda")),
        nat("IDN", "Indonesian", listOf("Jay", "Thom", "Ragnar", "Nathan", "Marselino"), listOf("Idzes", "Haye", "Oratmangoen", "Tjoe-A-On", "Ferdinan")),
        nat("VIE", "Vietnamese", listOf("Nguyen", "Do", "Pham", "Bui", "Vu"), listOf("Quang Hai", "Hung Dung", "Tuan Hai", "Hoang Viet Anh", "Van Thanh")),
        nat("MAS", "Malaysian", listOf("Arif", "Dion", "Matthew", "Safawi", "Syamer"), listOf("Aiman", "Cools", "Davies", "Rasid", "Kutty")),
        nat("NZL", "New Zealander", listOf("Chris", "Liberato", "Sarpreet", "Joe", "Matthew"), listOf("Wood", "Cacace", "Singh", "Bell", "Garbett")),
        nat("SYR", "Syrian", listOf("Omar", "Pablo", "Ibrahim", "Ammar", "Ezequiel"), listOf("Khribin", "Sabbag", "Hesar", "Ramadan", "Ham")),
        nat("LIB", "Lebanese", listOf("Hassan", "Bassel", "Rabih", "Kassem", "Soony"), listOf("Maatouk", "Jradi", "Ataya", "El Zein", "Saad")),
        nat("OMN", "Omani", listOf("Issam", "Jameel", "Salaah", "Harib", "Mohsin"), listOf("Al-Sabhi", "Al-Yahmadi", "Al-Yahyaei", "Al-Saadi", "Al-Ghassani")),
        nat("SGP", "Singaporean", listOf("Ikhsan", "Hariss", "Shawal", "Safuwan", "Faris"), listOf("Fandi", "Harun", "Anuar", "Baharudin", "Ramli"))
    )

    private fun nat(code: String, demonym: String, firstNames: List<String>, surnames: List<String>): Nationality {
        return Nationality(
            id = "nat_${code.lowercase()}",
            demonym = demonym,
            countryId = code,
            firstNames = firstNames,
            surnames = surnames
        )
    }
}
