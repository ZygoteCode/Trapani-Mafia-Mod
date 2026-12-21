#!/usr/bin/env python3
"""
The catalogue of what stands inside the houses, the shops and the offices of Trapani, and of what stands along its streets
(docs/studi/BLOCCHI_ARREDI_PERSONAGGI.md, sections 3 and 4): for each model of art/blockbench the blocks it makes, how many cells it takes, what it sounds like, whether it
gives light, its names in Italian, English and Sicilian.

tools/sync_arredi.py reads it and writes, besides the files of every piece, src/features/arredi/main/resources/data/trapani_mafia/
arredi/interni.json: from there the mod registers the blocks (ArrediInterni) and the generator knows how much room they take
(Furnisher). The shapes are those of the models, cell by cell.

Fields of a piece (PIECES):
  names    Italian, English, Sicilian; or a name for each of the paints: paint -> (Italian, English, Sicilian)
  form     f feminine, m masculine, p plural, where the paint must agree with the name (FORMS)
  parts    the cells it takes: (east, up, towards whoever uses it) from the first one; one cell when missing
  paints   (stem of the texture, paints): a block for each, <model>_<paint>; the model is drawn in the first
  sound    wood stone metal glass wool
  hard     how long it takes to break (1 when missing)
  light    the light it gives when lit; with "switch", a click turns it on and off
  switch   the export shown when lit, or the names of the elements that glow (with the same export)
  soft     True for what one walks through: pictures, lamps, mats
  seat     the height of the seat in pixels, for what one sits on
  walk     True for what is as thin as a railing: it stops whoever walks into it, but the citizens find their way by it
  shape    the box of the piece, when the one of its model is not right: [x0, y0, z0, x1, y1, z1], or one for each cell
  made     the kind of block, where a plain piece is not enough (ArrediInterni): semaforo, scritta, insegna, bandiera, civico, citofono, fontanella
  text     where the game writes on it: dict(part, at=(x, y, z) the middle of the strip, size=(wide, high), back=z of the other face that
           has the same words, ink, font)
"""
COLOURS = {
    "giallo": ("giallo", "Yellow", "giallu"), "marrone": ("marrone", "Brown", "marruni"), "rossa": ("rossa", "Red", "russa"), "blu": ("blu", "Blue", "blu"),
    "gialla": ("gialla", "Yellow", "gialla"), "nera": ("nera", "Black", "nìvura"), "azzurra": ("azzurra", "Light Blue", "cilesti"),
    "noce": ("di noce", "Walnut", "di nuci"), "castagno": ("di castagno", "Chestnut", "di castagna"), "bianco": ("bianco", "White", "jancu"),
    "bianca": ("bianca", "White", "janca"), "crema": ("crema", "Cream", "crema"), "bordeaux": ("bordeaux", "Burgundy", "bordò"),
    "azzurro": ("azzurro", "Blue", "cilesti"), "verde": ("verde", "Green", "virdi"), "rosa": ("rosa", "Pink", "rosa"), "grigio": ("grigio", "Grey", "griciu"),
    "arance": ("arance", "Orange", "aranci"), "limoni": ("limoni", "Lemon", "lumìi"), "pomodori": ("pomodori", "Tomato", "pumadoru"),
    "verdura": ("verdura", "Vegetable", "virdura"), "formaggi": ("formaggi", "Cheese", "furmaggi"), "olive": ("olive", "Olive", "alivi"), "dolciumi": ("dolciumi", "Sweets", "duci"),
    "scarpe": ("scarpe", "Shoe", "scarpi"), "casalinghi": ("casalinghi", "Household", "robbi di casa"), "giocattoli": ("giocattoli", "Toy", "jocattuli"), "souvenir": ("ricordi di Trapani", "Souvenir", "ricordi di Tràpani"), "abiti": ("abiti", "Dress", "vistiti"),
    "borse": ("borse", "Bag", "bursi"), "stoffe": ("stoffe", "Fabric", "stoffi"), "rosso": ("rosso", "Red", "russu"),
    "melanzane": ("melanzane", "Aubergine", "milinciani"), "libri": ("libri", "Book", "libbra"), "vestiti": ("vestiti", "Clothes", "vistiti"),
    "dolci": ("dolci", "Pastry", "duci"), "pane": ("pane", "Bakery", "pani"), "fiori": ("fiori", "Flower", "ciuri"), "frutta": ("frutta", "Fruit", "frutta"),
    "gioielli": ("coralli", "Coral", "curaddi"), "pomodoro": ("pasta al pomodoro", "Tomato Pasta", "pasta câ sarsa"),
    "busiate": ("busiate al pesto trapanese", "Busiate with Trapani Pesto", "busiati cu l'agghia"), "cuscus": ("cùscusu di pesce", "Fish Couscous", "cùscusu"), "bottiglie": ("bottiglie", "Bottle", "buttigghi"), "farmacia": ("farmacia", "Pharmacy", "farmacìa"),
    "attrezzi": ("ferramenta", "Hardware", "firramenta"), "elettro": ("elettrodomestici", "Electrical Goods", "elettrodomèstici"),
    "ceramiche": ("ceramiche", "Ceramics", "ciràmichi"), "tende": ("un ufficio", "Office", "un uffiziu"), "tendina": ("una trattoria", "Trattoria", "na tratturìa"), "beige": ("beige", "Beige", "beige"), "muratura": ("in muratura", "Masonry", "di muratura"), "legno": ("di legno", "Wooden", "di lignu"),
}
# the same for the names that are feminine, and for those of a kitchen that are not: (Italian, Sicilian)
FORMS = {"f": {"bianco": ("bianca", "janca"), "grigio": ("grigia", "griscia"), "azzurro": ("azzurra", "cilesti"), "rosso": ("rossa", "russa")}, "m": {"bianca": ("bianco", "jancu")}, "p": {"bianca": ("bianchi", "janchi")}}
WOODS = ("mobili", ["noce", "castagno", "bianco"])
KITCHEN = ("cucina", ["muratura", "legno", "bianca"])
TALL = [(0, 0, 0), (0, 1, 0)]
LONG = [(0, 0, 0), (1, 0, 0)]
DEEP = [(0, 0, 0), (0, 0, 1)]
SQUARE = [(0, 0, 0), (1, 0, 0), (0, 0, 1), (1, 0, 1)]
BIG = [(0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 0)]
HOUSE = [(x, y, z) for z in (0, 1) for y in (0, 1, 2) for x in (0, 1, 2)]
POST = [(0, 0, 0), (0, 1, 0), (0, 2, 0)]
BAY = [(x, y, 0) for y in range(5) for x in (0, 1)]  # a window or a door of the station, two blocks by five
WIDE = [(x, y, 0) for y in range(8) for x in (0, 1, 2)]  # the openings of a palace, three blocks wide and up to eight high
MAST = [(0, k, 0) for k in range(4)]

# the canvas of the lidi
CANVAS = {"blu": ("blu", "Blue", "blu"), "giallo": ("giallo", "Yellow", "giallu"), "verde": ("verde", "Green", "virdi"), "rosso": ("rosso", "Red", "russu"), "arancio": ("arancio", "Orange", "aranciu")}


def tinted(it, en, scn, paints):
    """A name for each paint, the colour where each language wants it; the same for feminine names: "Sedia a sdraio, blu"."""
    return {p: (it + ", " + a, b + " " + en, scn + ", " + c) for p, (a, b, c) in paints.items()}


# the road signs, and the signs that stand out from the walls of the shops
ROAD_SIGNS = {
    "divieto_accesso": ("Cartello di divieto d'accesso", "No Entry Sign", "Cartellu: nun si trasi"),
    "senso_unico": ("Cartello di senso unico", "One Way Sign", "Cartellu: sensu ùnicu"),
    "divieto_sosta": ("Cartello di divieto di sosta", "No Parking Sign", "Cartellu: nun si posteggia"),
    "stop": ("Cartello di stop", "Stop Sign", "Cartellu: firmàtivi"),
    "precedenza": ("Cartello di dare precedenza", "Give Way Sign", "Cartellu: dari passu"),
    "attraversamento": ("Cartello di attraversamento pedonale", "Pedestrian Crossing Sign", "Cartellu: passa genti"),
    "parcheggio": ("Cartello di parcheggio", "Parking Sign", "Cartellu: pusteggiu"),
    "area_pedonale": ("Cartello di area pedonale", "Pedestrian Area Sign", "Cartellu: sulu a pedi"),
    "bambini": ("Cartello di pericolo, bambini", "Children Crossing Sign", "Cartellu: accura ê picciriddi"),
    "passaggio_livello": ("Cartello di passaggio a livello", "Level Crossing Sign", "Cartellu: passaggiu a liveddu"),
    "curve": ("Cartello di doppia curva", "Bends Ahead Sign", "Cartellu: curvi"),
    "divieto_camion": ("Cartello di divieto ai mezzi pesanti", "No Lorries Sign", "Cartellu: nenti camiu"),
    "porto_sinistra": ("Cartello del percorso dei camion, a sinistra", "Lorry Route Sign, Left", "Cartellu dî camiu, a manu manca"),
    "porto_destra": ("Cartello del percorso dei camion, a destra", "Lorry Route Sign, Right", "Cartellu dî camiu, a manu destra"),
    "porto_dritto": ("Cartello del percorso dei camion, dritto", "Lorry Route Sign, Straight On", "Cartellu dî camiu, drittu"),
    "limite_30": ("Cartello del limite di 30", "30 Speed Limit Sign", "Cartellu: lìmiti 30"),
    "limite_40": ("Cartello del limite di 40", "40 Speed Limit Sign", "Cartellu: lìmiti 40"),
    "limite_50": ("Cartello del limite di 50", "50 Speed Limit Sign", "Cartellu: lìmiti 50"),
    "limite_80": ("Cartello del limite di 80", "80 Speed Limit Sign", "Cartellu: lìmiti 80"),
    "limite_100": ("Cartello del limite di 100", "100 Speed Limit Sign", "Cartellu: lìmiti 100"),
}
FLAGS = {
    "bar": ("Insegna a bandiera del bar", "Bar Flag Sign", "Nzigna dû bar"),
    "gelateria": ("Insegna a bandiera della gelateria", "Ice Cream Flag Sign", "Nzigna dî gilati"),
    "pasticceria": ("Insegna a bandiera della pasticceria", "Pastry Shop Flag Sign", "Nzigna dî duci"),
    "panificio": ("Insegna a bandiera del panificio", "Bakery Flag Sign", "Nzigna dû panificiu"),
    "pescheria": ("Insegna a bandiera della pescheria", "Fishmonger Flag Sign", "Nzigna dû pisci"),
    "macelleria": ("Insegna a bandiera della macelleria", "Butcher Flag Sign", "Nzigna dâ carni"),
    "trattoria": ("Insegna a bandiera della trattoria", "Trattoria Flag Sign", "Nzigna dâ tratturìa"),
    "pizzeria": ("Insegna a bandiera della pizzeria", "Pizzeria Flag Sign", "Nzigna dâ pizzarìa"),
    "albergo": ("Insegna a bandiera dell'albergo", "Hotel Flag Sign", "Nzigna di l'albergu"),
    "parrucchiere": ("Insegna a bandiera del parrucchiere", "Hairdresser Flag Sign", "Nzigna dû varveri"),
    "ottica": ("Insegna a bandiera dell'ottica", "Optician Flag Sign", "Nzigna di l'ucchiali"),
    "libreria": ("Insegna a bandiera della libreria", "Bookshop Flag Sign", "Nzigna dî libbra"),
    "ferramenta": ("Insegna a bandiera della ferramenta", "Hardware Flag Sign", "Nzigna dâ firramenta"),
    "fiori": ("Insegna a bandiera del fioraio", "Florist Flag Sign", "Nzigna dî ciuri"),
    "tabacchi": ("Insegna dei tabacchi", "Tobacconist Sign", "Nzigna dû tabbaccaru"),
}

PIECES = {
    # the furniture of wood
    "armadio": dict(names=("Armadio", "Wardrobe", "Armuarru"), parts=TALL, paints=WOODS, sound="wood", hard=1.5),
    "credenza": dict(form="f", names=("Credenza", "Sideboard", "Cridenza"), parts=TALL, paints=WOODS, sound="wood", hard=1.5),
    "libreria": dict(form="f", names=("Libreria", "Bookcase", "Libbrarìa"), parts=TALL, paints=WOODS, sound="wood", hard=1.5),
    "como": dict(names=("Comò", "Chest of Drawers", "Cumò"), parts=TALL, paints=WOODS, sound="wood", hard=1.5),
    "comodino": dict(names=("Comodino", "Bedside Table", "Culunnetta"), paints=WOODS, sound="wood", light=9, switch={"paralume": 15}),
    "scrivania": dict(form="f", names=("Scrivania", "Desk", "Scrivanìa"), parts=LONG, paints=WOODS, sound="wood", hard=1.5),
    # beds
    "letto_ferro": dict(names=("Letto matrimoniale di ferro", "Iron Double Bed", "Lettu di ferru"), parts=SQUARE, paints=("letto", ["crema", "azzurro", "bordeaux"]), sound="wool"),
    "letto_legno": dict(names=("Letto matrimoniale", "Double Bed", "Lettu di du pirsuni"), parts=SQUARE, paints=("letto", ["crema", "bordeaux", "azzurro", "verde"]), sound="wool"),
    "letto_singolo": dict(names=("Letto singolo", "Single Bed", "Littinu"), parts=DEEP, paints=("letto", ["azzurro", "rosa", "verde"]), sound="wool"),
    # to sit on
    "divano": dict(names=("Divano", "Sofa", "Divanu"), parts=LONG, paints=("divano", ["verde", "bordeaux", "grigio", "beige"]), sound="wool", seat=8.8),
    "poltrona": dict(form="f", names=("Poltrona", "Armchair", "Pultruna"), paints=("divano", ["verde", "bordeaux", "grigio", "beige"]), sound="wool", seat=8.8),
    "sedia_moderna": dict(names=("Sedia di metallo e skai", "Metal Kitchen Chair", "Seggia di mitallu"), sound="metal", hard=0.8, seat=8),
    "sedia_ufficio": dict(names=("Sedia da ufficio", "Office Chair", "Seggia d'uffiziu"), sound="wool", hard=0.8, seat=8.2),
    # tables
    "tavolo_fiori": dict(names=("Tavolo con la cerata a fiori", "Table with Flowered Oilcloth", "Tavula câ ncirata a ciuri"), sound="wood"),
    "tavolo_quadri": dict(names=("Tavolo con la tovaglia a quadri", "Table with Checked Cloth", "Tavula câ tuvagghia a quatri"), sound="wood"),
    "tavolo_bianco": dict(names=("Tavolo con la tovaglia bianca", "Table with White Cloth", "Tavula câ tuvagghia janca"), sound="wood"),
    "tavolo_carte": dict(names=("Tavolo da carte", "Card Table", "Tavula pî carti"), sound="wood"),
    "tavolo_noce": dict(names=("Tavolo di noce", "Walnut Table", "Tavula di nuci"), sound="wood"),
    "tavolo_lungo": dict(names=("Tavolo della domenica", "Sunday Lunch Table", "Tavula dâ dumìnica"), parts=LONG, sound="wood"),
    # the kitchen
    "cucina_piano": dict(form="m", names=("Piano da cucina", "Kitchen Worktop", "Chianu di cucina"), paints=KITCHEN, sound="stone", hard=1.5),
    "cucina_lavello": dict(form="m", names=("Lavello", "Kitchen Sink", "Lavanninu"), paints=KITCHEN, sound="stone", hard=1.5),
    "cucina_fornelli": dict(form="p", names=("Fornelli con la moka", "Cooker with Coffee Pot", "Furneddi câ cafittera"), paints=KITCHEN, sound="metal", hard=1.5),
    "cucina_pensile": dict(form="m", names=("Pensile da cucina", "Kitchen Wall Cupboard", "Stipu di cucina"), paints=KITCHEN, sound="wood"),
    "cucina_cappa": dict(names=("Cappa", "Cooker Hood", "Cappa dû fumu"), paints=KITCHEN, sound="metal"),
    "frigorifero": dict(names=("Frigorifero", "Refrigerator", "Friggidaru"), parts=TALL, sound="metal", hard=2),
    # the bathroom
    "wc": dict(names=("Water", "Toilet", "Water"), sound="stone", hard=1.5),
    "bidet": dict(names=("Bidè", "Bidet", "Bidè"), sound="stone", hard=1.5),
    "lavabo": dict(names=("Lavabo", "Washbasin", "Lavandinu"), sound="stone", hard=1.5),
    "specchio_bagno": dict(names=("Specchio da bagno con la luce", "Bathroom Mirror with Light", "Specchiu dû bagnu câ luci"), sound="glass", hard=0.4, soft=True, light=9, switch={"luce": 15}),
    "vasca": dict(names=("Vasca da bagno", "Bathtub", "Vasca dû bagnu"), parts=LONG, sound="stone", hard=2),
    "doccia": dict(names=("Doccia", "Shower", "Ducchia"), parts=TALL, sound="glass"),
    "lavatrice": dict(names=("Lavatrice", "Washing Machine", "Lavatrici"), sound="metal", hard=2),
    "asciugamano": dict(names=("Asciugamano", "Towel on its Rail", "Tuvagghia di facci"), sound="wool", hard=0.3, soft=True),
    "tappetino": dict(names=("Tappetino", "Bath Mat", "Tappitinu"), sound="wool", hard=0.2, soft=True),
    # what plugs in, and light
    "televisore": dict(names=("Televisore", "Television", "Tilivisioni"), sound="glass", light=6, switch="televisore_acceso"),
    "tv_tubo": dict(names=("Televisore a tubo", "Old Television", "Tilivisioni vecchia"), sound="glass", light=6, switch="tv_tubo_acceso"),
    "termosifone": dict(names=("Termosifone", "Radiator", "Tirmusifuni"), sound="metal"),
    "ventilatore_piantana": dict(names=("Ventilatore a piantana", "Standing Fan", "Vintilaturi"), sound="metal", shape=[4, 0, 4, 12, 24, 11]),
    "lampadario": dict(names=("Lampadario", "Chandelier", "Lampadariu"), sound="metal", hard=0.5, soft=True, light=15, switch={"paralume_0": 15, "paralume_1": 15, "paralume_2": 15, "paralume_3": 15}),
    "plafoniera": dict(names=("Plafoniera", "Ceiling Lamp", "Plafunera"), sound="glass", hard=0.4, soft=True, light=14, switch={"vetro": 15}),
    "plafoniera_neon": dict(names=("Neon", "Neon Tube Lamp", "Neonni"), sound="glass", hard=0.4, soft=True, light=15, switch={"tubi": 15}),
    # on the walls
    "quadro_saline": dict(names=("Quadro delle saline", "Picture of the Salt Pans", "Quatru dî salini"), sound="wood", hard=0.3, soft=True),
    "quadro_barca": dict(names=("Quadro della barca", "Picture of a Boat", "Quatru dâ varca"), sound="wood", hard=0.3, soft=True),
    "quadro_erice": dict(names=("Quadro di Erice", "Picture of Erice", "Quatru di Èrici"), sound="wood", hard=0.3, soft=True),
    "quadro_egadi": dict(names=("Stampa delle Egadi", "Print of the Egadi", "Stampa di l'Ègadi"), sound="wood", hard=0.3, soft=True),
    "foto_famiglia": dict(names=("Fotografia di famiglia", "Family Photograph", "Fotografìa dâ famigghia"), sound="wood", hard=0.3, soft=True),
    "calendario": dict(names=("Calendario", "Calendar", "Calannariu"), sound="wool", hard=0.2, soft=True),
    "bacheca": dict(names=("Bacheca di sughero", "Cork Board", "Bacheca di sùvaru"), sound="wood", hard=0.3, soft=True),
    "cassette_postali": dict(names=("Cassette postali", "Letter Boxes", "Cascitti dâ posta"), sound="metal", hard=1, soft=True),
    "orologio_parete": dict(names=("Orologio da parete", "Wall Clock", "Roggiu di muru"), sound="wood", hard=0.3, soft=True),
    "specchio_parete": dict(names=("Specchio ovale", "Oval Mirror", "Specchiu a ovu"), sound="glass", hard=0.3, soft=True),
    "ascensore": dict(names=("Porta dell'ascensore", "Lift Door", "Porta di l'ascinzuri"), parts=TALL, sound="metal", hard=3, walk=True),
    # things
    "appendiabiti": dict(names=("Appendiabiti", "Coat Rack", "Appinnituri"), sound="wood", hard=0.4, soft=True),
    "dispensa": dict(names=("Dispensa con le conserve", "Larder with Preserves", "Dispenza chî cunsirvati"), parts=TALL, sound="wood"),
    "scaffale_attrezzi": dict(names=("Scaffale degli attrezzi", "Tool Shelf", "Scaffali dî firramenti"), parts=TALL, sound="metal"),
    "scatoloni": dict(names=("Scatoloni", "Cardboard Boxes", "Scatuluna"), sound="wool", hard=0.4),
    "damigiana": dict(names=("Damigiana di vino", "Wine Demijohn", "Dammiggiana di vinu"), sound="glass", hard=0.6),
    "bicicletta": dict(names=("Bicicletta", "Bicycle", "Bicicletta"), parts=LONG, sound="metal", hard=0.8, shape=[0, 0, 11, 32, 18, 16]),
    "banco_lavoro": dict(names=("Banco da lavoro", "Workbench", "Bancu di travagghiu"), parts=LONG, sound="wood", hard=1.5),
    "trecce_aglio": dict(names=("Trecce d'aglio rosso", "Braids of Red Garlic", "Trizzi d'agghia russa"), sound="wool", hard=0.2, soft=True),
    "meloni_appesi": dict(names=("Meloni gialli appesi", "Hanging Yellow Melons", "Muluna di nvernu appinnuti"), sound="wool", hard=0.2, soft=True),
    "pianta_salotto": dict(names=("Pianta da salotto", "House Plant", "Chianta di salottu"), sound="stone", hard=0.5, shape=[4, 0, 4, 12, 12, 12]),
    "ringhiera_rampa": dict(names=("Ringhiera della scala", "Stair Railing", "Ringhiera dâ scala"), sound="metal", hard=1, shape=[14, 0, 0, 16, 16, 16], walk=True),
    "ringhiera_rampa_sinistra": dict(names=("Ringhiera della scala, a sinistra", "Stair Railing, Left", "Ringhiera dâ scala, a manca"), sound="metal", hard=1, shape=[0, 0, 0, 2, 16, 16], walk=True),
    "ringhiera_vano": dict(names=("Ringhiera del vano scala", "Stairwell Railing", "Ringhiera dû vanu scala"), sound="metal", hard=1, shape=[0, 0, 0, 16, 16, 2], walk=True),
    "ringhiera_vano_angolo": dict(names=("Ringhiera del vano scala ad angolo", "Stairwell Corner Railing", "Ringhiera dû vanu scala a cantunera"), sound="metal", hard=1, shape=[0, 0, 0, 16, 16, 2], walk=True),
    # ---- the shops, the bars, the offices (models of tools/gen_botteghe.py, art/blockbench/botteghe)
    "vetrina_strada": dict(names=("Vetrina di", "Shop Window", "Vitrina di"), parts=[(0, 0, 0), (0, 1, 0), (0, 2, 0)], sound="glass", hard=1, paints=("merce", [
        "libri", "vestiti", "dolci", "pane", "fiori", "frutta", "gioielli", "bottiglie", "farmacia", "attrezzi", "elettro", "ceramiche", "tende", "tendina"])),
    "vetrina_strada_vera": dict(names=("Vetrina con la merce", "Shop Window with its Goods", "Vitrina câ mircanzìa"), parts=[(0, 0, 0), (0, 1, 0), (0, 2, 0)], sound="glass", hard=1, made="vetrina"),
    # the bar
    "scaffale_bottiglie": dict(names=("Scaffale delle bottiglie", "Bottle Shelf", "Scaffali dî buttigghi"), parts=TALL, sound="wood", hard=1.5),
    "macinadosatore": dict(names=("Macinino dosatore", "Coffee Grinder", "Màcinu dû cafè"), sound="metal", hard=0.8),
    "cassa_bar": dict(names=("Cassa del bar", "Bar Till", "Cascia dû bar"), sound="wood", hard=2),
    "banco_gelati": dict(names=("Banco dei gelati", "Ice Cream Counter", "Bancu dî gilati"), sound="metal", hard=2),
    "pozzetto_granita": dict(names=("Pozzetto delle granite", "Granita Wells", "Puzzettu dâ granita"), sound="metal", hard=2),
    "frigo_bibite": dict(names=("Frigorifero delle bibite", "Drinks Refrigerator", "Friggidaru dî bìbbiti"), parts=TALL, sound="glass", hard=2, light=7),
    "sgabello_bancone": dict(names=("Sgabello da bar", "Bar Stool", "Scannu dû bar"), sound="metal", hard=0.8, seat=13),
    "sedia_bistrot": dict(names=("Sedia di legno curvato", "Bentwood Chair", "Seggia di lignu curvatu"), sound="wood", hard=0.8, seat=7.8),
    "vetrina_tavola_calda": dict(names=("Vetrina della tavola calda", "Hot Food Display", "Vitrina dâ tàvula càuda"), sound="glass", hard=1.5, light=8),
    # bread, meat, groceries, fruit
    "scaffale_pane": dict(names=("Scaffale del pane", "Bread Shelf", "Scaffali dû pani"), parts=TALL, sound="wood"),
    "banco_panificio": dict(names=("Banco del panificio", "Bakery Counter", "Bancu dû panificiu"), sound="wood", hard=2),
    "forno_pane": dict(names=("Forno a legna", "Wood-fired Oven", "Furnu a ligna"), parts=[(0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 0)], sound="stone", hard=3, light=9),
    "cesta_pane": dict(names=("Cesta di pane", "Bread Basket", "Panaru di pani"), sound="wool", hard=0.3),
    "bilancia_bottega": dict(names=("Bilancia da bottega", "Shop Scales", "Valanza di putìa"), sound="metal", hard=0.6),
    "banco_macelleria": dict(names=("Banco della carne", "Butcher's Counter", "Bancu dâ carni"), sound="glass", hard=1.5),
    "ceppo_macellaio": dict(names=("Ceppo del macellaio", "Butcher's Block", "Zuccu dû vuccieri"), sound="wood", hard=2),
    "affettatrice": dict(names=("Affettatrice", "Slicing Machine", "Affittatrici"), sound="metal", hard=0.8),
    "scaffale_alimentari": dict(names=("Scaffale degli alimentari", "Grocery Shelf", "Scaffali di putìa"), parts=TALL, sound="metal"),
    "cassetta_frutta": dict(names=("Cassetta di", "Crate", "Cascitta di"), paints=("frutta", ["arance", "limoni", "pomodori", "melanzane"]), sound="wood", hard=0.4),
    "espositore_frutta": dict(names=("Banco di", "Stand", "Bancu di"), paints=("frutta", ["arance", "limoni", "pomodori", "melanzane"]), sound="wood", hard=0.8),
    # tobacco, chemist, tools, barber, clothes, jewels, books
    "parete_tabacchi": dict(names=("Cassettiera della tabaccheria", "Tobacconist's Drawers", "Casciuneddi dû tabbaccaru"), parts=TALL, sound="wood"),
    "banco_tabacchi": dict(names=("Banco della tabaccheria", "Tobacconist's Counter", "Bancu dû tabbaccaru"), sound="wood", hard=2),
    "scaffale_farmacia": dict(names=("Scaffale della farmacia", "Pharmacy Shelf", "Scaffali dâ farmacìa"), parts=TALL, sound="metal"),
    "scaffale_albarelli": dict(names=("Scaffale degli albarelli", "Shelf of Majolica Jars", "Scaffali di l'arbareddi"), parts=TALL, sound="wood"),
    "banco_farmacia": dict(names=("Banco della farmacia", "Pharmacy Counter", "Bancu dâ farmacìa"), sound="wood", hard=2),
    "pannello_attrezzi": dict(names=("Pannello degli attrezzi", "Tool Board", "Pannellu dî firramenti"), sound="metal", hard=0.4, soft=True),
    "poltrona_barbiere": dict(names=("Poltrona da barbiere", "Barber's Chair", "Pultruna dû varveri"), sound="wool", hard=1.5, seat=8.6),
    "specchiera_barbiere": dict(names=("Specchiera da barbiere", "Barber's Mirror", "Specchiu dû varveri"), parts=TALL, sound="glass", hard=0.8),
    "scaffale_scarpe": dict(names=("Scaffale delle scarpe", "Shoe Shelf", "Scaffali dî scarpi"), parts=TALL, sound="wood"),
    "stand_abiti": dict(names=("Stand degli abiti", "Clothes Rail", "Appinnituri dî vistiti"), sound="wool", hard=0.5),
    "manichino": dict(names=("Manichino", "Shop Dummy", "Manichinu"), parts=TALL, sound="wool", hard=0.5),
    "vetrinetta_gioielli": dict(names=("Vetrinetta dei coralli", "Coral Jewellery Case", "Vitrinedda dî curaddi"), sound="glass", hard=1),
    "banco_corallaro": dict(names=("Banco del corallaro", "Coral Carver's Bench", "Bancu dû curaddaru"), parts=LONG, sound="wood", hard=1.5),
    "tavolo_libri": dict(names=("Tavolo dei libri", "Table of Books", "Tàvula dî libbra"), sound="wood"),
    "chiavi_albergo": dict(names=("Chiavi dell'albergo", "Hotel Key Rack", "Chiavi di l'albergu"), sound="wood", hard=0.4, soft=True),
    # the offices, the courts, the police
    "scrivania_ufficio": dict(names=("Scrivania d'ufficio", "Office Desk", "Scrivanìa d'uffiziu"), parts=LONG, sound="wood", hard=1.5),
    "schedario": dict(names=("Schedario", "Filing Cabinet", "Schidariu"), sound="metal", hard=2),
    "pila_pratiche": dict(names=("Pila di pratiche", "Pile of Files", "Munzeddu di pràtichi"), sound="wool", hard=0.3),
    "sportello": dict(names=("Sportello", "Service Counter", "Spurteddu"), parts=[(0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 0)], sound="glass", hard=2),
    "eliminacode": dict(names=("Distributore dei numeri", "Queue Ticket Machine", "Màchina dî nùmmara"), sound="metal", hard=1.5),
    "panca_attesa": dict(names=("Panca della sala d'attesa", "Waiting Room Bench", "Panca di l'aspittata"), parts=LONG, sound="metal", seat=8.2),
    "bandiere_ufficio": dict(names=("Bandiere", "Flags", "Banneri"), parts=TALL, sound="wool", hard=0.6),
    "bandiere_facciata": dict(names=("Bandiere sulla facciata", "Flags on the Front", "Banneri ntâ facciata"), sound="wool", hard=0.6, soft=True),
    "fotocopiatrice": dict(names=("Fotocopiatrice", "Photocopier", "Fotocupiatrici"), sound="metal", hard=2),
    "distributore_acqua": dict(names=("Distributore dell'acqua", "Water Cooler", "Màchina di l'acqua"), sound="glass", hard=1),
    "bancomat": dict(names=("Bancomat", "Cash Machine", "Bancomat"), sound="metal", hard=3),
    "lavagna_indagini": dict(names=("Bacheca delle indagini", "Investigation Board", "Bacheca dî nnàggini"), parts=LONG, sound="wood", hard=0.4, soft=True),
    "menabo": dict(names=("Menabò della Gazzetta", "Newspaper Dummy Board", "Menabò dâ Gazzetta"), parts=LONG, sound="wood", hard=0.4, soft=True),
    "lavagna_scuola": dict(names=("Lavagna", "Blackboard", "Lavagna"), parts=LONG, sound="stone", hard=0.6, soft=True),
    "carta_geografica": dict(names=("Carta geografica", "Map", "Carta giogràfica"), sound="wool", hard=0.2, soft=True),
    "manifesto_comitato": dict(names=("Manifesto «Negozio libero»", "\"Free Shop\" Poster", "Manifestu «Putìa lìbbira»"), sound="wool", hard=0.2, soft=True),
    "scritta_legge": dict(names=("La legge è uguale per tutti", "All Equal before the Law", "La liggi è uguali pi tutti"), parts=[(0, 0, 0), (1, 0, 0), (2, 0, 0)], sound="stone", hard=1, soft=True),
    "banco_corte": dict(names=("Banco della corte", "Judges' Bench", "Bancu dâ curti"), sound="wood", hard=2),
    "banco_testimone": dict(names=("Banco dei testimoni", "Witness Stand", "Bancu dî tistimoni"), sound="wood", hard=2),
    "banco_piantone": dict(names=("Bancone d'ingresso", "Front Desk", "Bancu dû piantuni"), parts=LONG, sound="wood", hard=2),
    "branda_cella": dict(names=("Branda", "Bunk", "Branna"), parts=LONG, sound="stone", hard=2, seat=8),
    "pila_giornali": dict(names=("Pile di giornali", "Piles of Newspapers", "Munzeddi di giurnali"), sound="wool", hard=0.3),
    # school, health, sport
    "banco_scuola": dict(names=("Banco di scuola", "School Desk", "Bancu di scola"), sound="wood", hard=0.8, seat=7.6),
    "lettino_medico": dict(names=("Lettino da visita", "Examination Couch", "Littinu dû dutturi"), parts=LONG, sound="wool"),
    "cyclette": dict(names=("Cyclette", "Exercise Bike", "Cyclette"), sound="metal"),
    "panca_pesi": dict(names=("Panca con il bilanciere", "Weight Bench", "Panca dî pisi"), parts=DEEP, sound="metal"),
    "sacco_boxe": dict(names=("Sacco da boxe", "Punching Bag", "Saccu di boxe"), sound="wool", soft=True),
    # the church: plain furniture, no images
    "banco_chiesa": dict(names=("Banco di chiesa", "Pew", "Bancu di chiesa"), parts=LONG, sound="wood", seat=7.4),
    "banco_chiesa_corto": dict(names=("Banco di chiesa da uno", "Single Pew", "Banchiteddu di chiesa"), sound="wood", seat=7.4),
    "candeliere_votivo": dict(names=("Portacandele votivo", "Votive Candle Stand", "Candileri dî lumina"), sound="metal", light=10),
    "leggio": dict(names=("Leggio", "Lectern", "Liggìu"), sound="wood"),
    "acquasantiera": dict(names=("Acquasantiera", "Holy Water Stoup", "Acquasantera"), sound="stone", hard=2),
    "fiori_chiesa": dict(names=("Vaso di fiori bianchi", "Vase of White Flowers", "Grasta di ciuri janchi"), sound="glass", hard=0.4),
    "confessionale": dict(names=("Confessionale", "Confessional", "Cunfissiunali"), parts=[(0, 0, 0), (1, 0, 0), (0, 1, 0), (1, 1, 0)], sound="wood", hard=2),
    # on the tables, in the clubs, in the stores
    "coperto": dict(names=("Tavola apparecchiata,", "Table Setting", "Tàvula cunzata,"), paints=("piatti", ["pomodoro", "busiate", "cuscus"]), sound="glass", hard=0.3, soft=True, shape=[4, 0, 0, 12, 2, 16]),
    "cuscusiera": dict(names=("Cuscusiera", "Couscous Steamer", "Cuscusera"), sound="stone", hard=0.4, soft=True),
    "mafaradda": dict(names=("Mafaradda", "Semolina Bowl", "Mafaradda"), sound="stone", hard=0.4, soft=True),
    "testa_pesce_spada": dict(names=("Testa di pesce spada", "Swordfish Head", "Testa di piscispata"), sound="wool", hard=0.4, soft=True),
    "guantiera": dict(names=("Guantiera di dolci", "Wrapped Tray of Pastries", "Guantera di duci"), sound="wool", hard=0.2, soft=True),
    "set_tavolo_bar": dict(names=("Zuccheriera e giornale", "Sugar Bowl and Newspaper", "Zuccarera e giurnali"), sound="glass", hard=0.2, soft=True, shape=[4, 0, 4, 12, 2, 12]),
    "biliardo": dict(names=("Biliardo", "Billiard Table", "Bigghiardu"), parts=[(0, 0, 0), (1, 0, 0), (2, 0, 0), (0, 0, 1), (1, 0, 1), (2, 0, 1)], sound="wood", hard=2),
    "cassa_legno": dict(names=("Cassa di legno", "Wooden Crate", "Cascia di lignu"), sound="wood"),
    "pallet": dict(names=("Bancale di merci", "Pallet of Goods", "Bancali di mircanzìa"), sound="wood"),
    # what is put up in the streets for a day: the Thursday market, the feasts, a concert, the road works (section 4.5, NC-17, NC-19)
    "bancarella": dict(names=("Bancarella di", "Market Stall", "Bancu di"), parts=LONG, sound="wood",
                       paints=("merce_banco", ["frutta", "verdura", "formaggi", "olive", "dolciumi", "scarpe", "casalinghi", "giocattoli", "souvenir"])),
    "bancarella_appesa": dict(names=("Bancarella di", "Market Stall", "Bancu di"), parts=BIG, sound="wood", paints=("merce_appesa", ["abiti", "borse", "stoffe"])),
    "ombrellone_mercato": dict(names=("Ombrellone da mercato", "Market Umbrella", "Umbrilluni dû mircatu"), parts=[(0, 0, 0), (0, 1, 0), (0, 2, 0)], sound="wool", hard=0.6,
                               paints=("ombrellone", ["bianco", "verde", "rosso", "azzurro"])),
    "bancarella_pesce": dict(names=("Banco del pesce all'aperto", "Open-air Fish Stall", "Bancu dû pisci ô friscu"), parts=LONG, sound="metal"),
    "banchetto_calia": dict(names=("Banchetto di calia e simenza", "Calia e Simenza Stand", "Bancuni di calia e simenza"), parts=BIG, sound="wood", light=9),
    "striscione_gasolio": dict(names=("Striscione dei pescatori", "Fishermen's Banner", "Striscioni dî piscaturi"), parts=[(x, y, 0) for y in (0, 1) for x in (0, 1, 2)], sound="wool", hard=0.4, soft=True),
    "striscione_benvenuti": dict(names=("Striscione di benvenuto", "Welcome Banner", "Striscioni di bonarrivata"), parts=[(x, y, 0) for y in (0, 1, 2) for x in (0, 1, 2)], sound="wool", hard=0.4, soft=True),
    # the stations of the cableway of Erice
    "tornello": dict(names=("Tornello", "Turnstile", "Turnellu"), sound="metal", hard=2, walk=True, shape=[0.5, 0, 1.5, 8, 16, 14.5]),
    "biglietteria_automatica": dict(names=("Biglietteria automatica", "Ticket Machine", "Macchinetta dî biglietti"), parts=TALL, sound="metal", hard=2.5, light=6),
    "tavola_panoramica": dict(names=("Tavola panoramica", "Viewpoint Table", "Tàvula di vidiri luntanu"), sound="stone", hard=2),
    "scritta_funivia": dict(names=("Scritta della funivia", "Cableway Sign", "Scritta dâ funivìa"), parts=[(x, 0, 0) for x in (0, 1, 2)], sound="metal", soft=True),
    "passerella_nave": dict(names=("Passerella della nave", "Ship's Gangway", "Passaredda dâ navi"), parts=[(x, y, z) for y in (0, 1) for z in range(5) for x in (0, 1)], sound="metal", hard=2),
    "crosta_salina": dict(names=("Crosta di sale", "Salt Crust", "Crusta di sali"), sound="stone", hard=0.6, soft=True),
    "crosta_rotta": dict(names=("Crosta di sale rotta", "Broken Salt Crust", "Crusta di sali rutta"), sound="stone", hard=0.5, soft=True),
    "mamma_caura": dict(names=("Mamma caura, il fondo della casella", "Hard Bottom of a Salting Basin", "Mamma caura"), sound="stone", hard=0.8, soft=True),
    "mamma_rotta": dict(names=("Mamma caura bucata", "Holed Bottom of a Salting Basin", "Mamma caura spirtusata"), sound="stone", hard=0.8, soft=True),
    "cassette_vuote": dict(names=("Cassette del pesce vuote", "Empty Fish Crates", "Casci dû pisci vacanti"), sound="wool", hard=0.3),
    "edicola_giornali": dict(names=("Edicola dei giornali", "Newsstand", "Edìcula dî giurnali"), parts=HOUSE, sound="metal", hard=3),
    "chiosco": dict(names=("Chiosco della granita", "Granita Kiosk", "Chioscu dâ granita"), parts=HOUSE, sound="wood", hard=2.5),
    "casetta_natale": dict(names=("Casetta del mercatino di Natale", "Christmas Market Hut", "Casuzza dû mircatinu di Natali"),
                           parts=[(x, y, z) for z in (0, 1) for y in (0, 1, 2) for x in (0, 1)], sound="wood", hard=2, light=10),
    "palco_pedana": dict(names=("Pedana del palco", "Stage Platform", "Pidana dû palcu"), sound="wood"),
    "palco_traliccio": dict(names=("Traliccio del palco", "Stage Truss", "Tralicciu dû palcu"), sound="metal", shape=[4, 0, 4, 12, 16, 12]),
    "palco_trave": dict(names=("Trave del palco", "Stage Beam", "Travi dû palcu"), sound="metal", shape=[0, 4, 4, 16, 12, 12]),
    "faro_palco": dict(names=("Faro da palco", "Stage Light", "Faru dû palcu"), sound="metal", soft=True, light=14),
    "cassa_palco": dict(names=("Cassa acustica", "Loudspeaker", "Cascia dâ mùsica"), parts=TALL, sound="wood"),
    "microfono_palco": dict(names=("Microfono", "Microphone", "Micròfunu"), sound="metal", hard=0.4, soft=True),
    "transenna": dict(names=("Transenna", "Road Barrier", "Transenna"), parts=LONG, sound="metal", light=5),
    "cono_stradale": dict(names=("Cono stradale", "Traffic Cone", "Conu dâ strata"), sound="wool", hard=0.3),
    "cartello_lavori": dict(names=("Cartello dei lavori in corso", "Road Works Sign", "Cartellu dî travagghi"), sound="metal", hard=0.5, shape=[2, 0, 6, 14, 16, 12]),
    "cumulo_terra": dict(names=("Cumulo di terra", "Heap of Earth", "Munzeddu di terra"), sound="stone", hard=0.5),
    "valigia": dict(names=("Valigia", "Suitcase", "Valiggia"), form="f", paints=("valigia", ["rosso", "azzurro", "grigio"]), sound="wool", hard=0.4),
    # the sports hall
    "seggiolino": dict(names=("Seggiolino del palasport", "Arena Seat", "Siggiteddu dû palasport"), paints=("seggiolino", ["verde", "giallo", "bianco"]), sound="wool", hard=0.8, seat=6.6),
    # the signs of the streets (section 4.4) and what stands along them (4.2, 4.3)
    "cartello": dict(names=ROAD_SIGNS, parts=POST, paints=("cartello", list(ROAD_SIGNS)), sound="metal", hard=1.5, shape=[7, 0, 7, 9, 47, 9.4]),
    "cartello_citta": dict(names=("Cartello della città", "Town Sign", "Cartellu dâ citati"), parts=[(x, y, 0) for y in (0, 1, 2) for x in (0, 1)], sound="metal", hard=1.5, made="scritta",
                           text=dict(part=4, at=(16, 36.6, 7.14), size=(25, 6.4), ink="#1E1F22", font="segnaletica")),
    "semaforo": dict(names=("Semaforo", "Traffic Light", "Semàfuru"), parts=POST, sound="metal", hard=2, made="semaforo", shape=[6.6, 0, 6.6, 9.4, 48, 9.4]),
    "palina_fermata": dict(names=("Palina della fermata", "Bus Stop Sign", "Palina dâ firmata"), parts=POST, sound="metal", hard=1.5, made="scritta", shape=[7, 0, 7, 9, 47, 9],
                           text=dict(part=2, at=(8, 36.23, 6.94), size=(9.6, 2.9), back=9.06, ink="#1C4FA0", font="segnaletica")),
    "insegna_luminosa": dict(names=("Insegna luminosa", "Lit Shop Sign", "Nzigna a luci"), form="f", paints=("insegna_luminosa", ["bianca", "rossa", "blu", "verde", "gialla", "nera"]),
                             sound="metal", soft=True, light=9, made="insegna", text=dict(at=(8, 8, 12.6), size=(15, 7.4), ink="#F6F3EA", font="insegna")),
    "insegna_legno": dict(names=("Insegna di legno", "Painted Shop Sign", "Nzigna di lignu"), form="f", paints=("insegna_legno", ["verde", "noce", "bordeaux", "azzurra"]),
                          sound="wood", soft=True, light=8, made="insegna", text=dict(at=(8, 7.4, 14.3), size=(14.6, 6), ink="#E3C06A", font="corsivo")),
    "insegna_bandiera": dict(names=FLAGS, paints=("insegna_bandiera", list(FLAGS)), sound="metal", soft=True, light=6, made="bandiera"),
    "targa_via": dict(names=("Targa della via", "Street Name Plaque", "Targa dâ strata"), sound="stone", soft=True, made="scritta",
                      text=dict(at=(8, 8, 15.24), size=(10.2, 4.2), ink="#2B2A28", font="lapide")),
    "targa_monumento": dict(names=("Targa di marmo", "Marble Plaque", "Targa di màrmaru"), sound="stone", soft=True, made="scritta",
                            text=dict(at=(8, 7.4, 15.04), size=(12, 6.4), ink="#2B2A28", font="lapide")),
    "targa_restituita": dict(names=("Targa del bene restituito", "Plaque of the Property Given Back", "Targa dû beni turnatu"), sound="stone", soft=True, made="scritta",
                             text=dict(at=(8, 8, 14.84), size=(11.4, 8), ink="#2B2A28", font="lapide")),
    "treccia_aglio": dict(names=("Treccia d'aglio rosso di Nubia", "Plait of Nubia Red Garlic", "Trizza d'agghia russa di Nubia"), sound="wool", soft=True),
    "melone_appeso": dict(names=("Melone giallo di Paceco", "Paceco Winter Melon", "Muluni giarnu di Pàcicu"), sound="wool", soft=True),
    "alloro_porta": dict(names=("Alloro di San Giuseppe", "San Giuseppe's Laurel", "Addauru di San Giusippi"), sound="wool", soft=True),
    "manifesto_funebre": dict(names=("Manifesto funebre", "Death Notice", "Manifestu funebri"), sound="stone", soft=True, made="scritta",
                              text=dict(at=(8, 7.4, 15.74), size=(13, 9.2), ink="#1A1A1A", font="lapide")),
    "targa_ottone": dict(names=("Targa d'ottone", "Brass Plate", "Targa d'uttuni"), sound="metal", soft=True, made="scritta",
                         text=dict(at=(8, 7.8, 15.44), size=(7, 4.4), ink="#3A2B0E", font="lapide")),
    "targa_civico": dict(names=("Numero civico", "House Number", "Nùmmaru dâ casa"), sound="glass", hard=0.5, soft=True, made="civico"),
    "citofono": dict(names=("Citofono", "Door Intercom", "Citòfunu"), sound="metal", soft=True, made="citofono"),
    "fontanella": dict(names=("Fontanella", "Drinking Fountain", "Funtanedda"), sound="metal", hard=2.5, made="fontanella"),
    "cassetta_lettere": dict(names=("Cassetta delle lettere", "Post Box", "Cascitta dî littri"), parts=TALL, sound="metal", hard=2),
    "rastrelliera": dict(names=("Rastrelliera per biciclette", "Bicycle Rack", "Rastiddera dî bicicletti"), parts=LONG, sound="metal", hard=1.5),
    "cassonetto": dict(names=("Cassonetto", "Waste Container", "Cascittuni"), parts=LONG, paints=("cassonetto", ["verde", "azzurro", "giallo", "grigio"]), sound="metal", hard=2),
    "mastello": dict(names=("Mastello della differenziata", "Recycling Bin", "Mastedda dâ munnizza"), paints=("mastello", ["marrone", "giallo", "azzurro", "verde", "grigio"]), sound="wool", hard=0.5),
    "parchimetro": dict(names=("Parchimetro", "Parking Meter", "Parchìmitru"), parts=TALL, sound="metal", hard=2),
    "colonnina_ricarica": dict(names=("Colonnina di ricarica", "Charging Point", "Culunnina dâ currenti"), parts=TALL, sound="metal", hard=2, light=4),
    "colonnina_sos": dict(names=("Colonnina di soccorso", "Emergency Phone", "Culunnina di succursu"), parts=TALL, sound="metal", hard=2),
    "defibrillatore": dict(names=("Defibrillatore", "Defibrillator", "Difibbrillaturi"), sound="metal", hard=1, light=5),
    "bacheca": dict(names=("Bacheca con la mappa", "Notice Board", "Bacheca câ mappa"), parts=TALL, sound="wood", hard=1.5),
    "pietra_miliare": dict(names=("Pietra miliare", "Milestone", "Petra miliari"), sound="stone", hard=2, made="scritta", text=dict(at=(8, 7.6, 5.74), size=(5.4, 6.4), back=10.26, ink="#2B2A28", font="lapide")),
    "meridiana": dict(names=("Meridiana", "Sundial", "Miridiana"), form="f", sound="stone"),
    "dissuasore": dict(names=("Dissuasore di cemento", "Concrete Bollard", "Piruni di cimentu"), sound="stone", hard=2),
    "passaggio_livello": dict(names=("Passaggio a livello", "Level Crossing Gate", "Passaggiu a liveddu"), parts=[(0, k, 0) for k in range(5)], sound="metal", hard=2, shape=[5, 0, 5, 15.6, 73, 11]),
    "panchina_pietra": dict(names=("Panca di arenaria", "Sandstone Bench", "Assittaturi di petra"), parts=LONG, sound="stone", hard=2, seat=8),
    "semaforo_sbraccio": dict(names=("Semaforo a sbraccio", "Overhead Traffic Light", "Simàfuru a vrazzu"), parts=[(0, k, 0) for k in range(5)] + [(1, 4, 0), (2, 4, 0), (3, 4, 0)], sound="metal", hard=2, light=6, made="semaforo"),
    "lanterna_braccio": dict(names=("Lanterna col braccio di ferro", "Wrought Iron Bracket Lantern", "Lanterna cû vrazzu di ferru"), sound="metal", hard=1.5, light=15, soft=True),
    "torre_faro": dict(names=("Torre faro del porto", "Harbour Light Mast", "Turri faru dû portu"), parts=[(0, k, 0) for k in range(14)], sound="metal", hard=3, light=15),
    "sirena_lucatelli": dict(names=("Sirena di marmo", "Marble Siren", "Sirena di màrmuru"), parts=TALL, sound="stone", hard=2.5),
    "lampione_pastorale": dict(names=("Lampione nero a pastorale", "Black Crook Street Lamp", "Lampiuni nìuru a pasturali"), parts=[(0, k, 0) for k in range(6)] + [(0, 5, 1)], sound="metal", hard=2, light=15),
    "aiuola": dict(form="f", names=("Aiuola bordata", "Kerbed Flower Bed", "Aiola câ burdura"), sound="stone", hard=0.8, made="aiuola", shape=[0, 0, 0, 16, 2.6, 16]),
    "balaustra_lungomare": dict(names=("Balaustra del lungomare", "Seafront Balustrade", "Balaustrata dû lungumari"), sound="stone", hard=2, made="balaustra", shape=[2.4, 0, 2.4, 13.6, 16, 13.6]),
    "fioriera_tonda": dict(names=("Fioriera tonda di pietra", "Round Stone Planter", "Grasta tunna di petra"), sound="stone", hard=1.5, shape=[1, 0, 1, 15, 14, 15]),
    "fioriera": dict(names=("Fioriera con l'oleandro", "Oleander Planter", "Grasta granni cu l'oliànniru"), sound="stone", hard=1.5, shape=[0, 0, 0, 16, 16, 16]),
    # the monuments: what a wall of blocks cannot draw
    "statua_garibaldi": dict(names=("Statua di Garibaldi", "Statue of Garibaldi", "Statua di Garibaldi"), parts=POST, sound="stone", hard=2.5),
    "piedistallo_garibaldi": dict(names=("Piedistallo di Garibaldi", "Pedestal of Garibaldi", "Pidistallu di Garibaldi"), parts=MAST, sound="stone", hard=2.5, shape=[0, 0, 0, 16, 16, 16]),
    "leone_bronzo": dict(names=("Leone di bronzo", "Bronze Lion", "Liuni di brunzu"), parts=[(0, 0, 0), (1, 0, 0), (2, 0, 0), (2, 1, 0), (2, 0, 1)], sound="metal", hard=3),
    "arco_stazione": dict(names=("Porta ad arco della stazione", "Station Arched Door", "Porta a arcu dâ stazzioni"), parts=BAY, sound="stone", hard=2.5),
    "arco_stazione_aperto": dict(names=("Arco aperto della stazione", "Station Open Arch", "Arcu apertu dâ stazzioni"), parts=BAY, sound="stone", hard=2.5, soft=True),
    "finestra_stazione": dict(names=("Finestra della stazione", "Station Window", "Finestra dâ stazzioni"), parts=BAY, sound="stone", hard=2.5),
    "finestra_hotel": dict(names=("Finestra col balcone di pietra", "Window with Stone Balcony", "Finestra cû barcuni di petra"), parts=BAY, sound="stone", hard=2.5),
    "finestra_hotel_bassa": dict(names=("Finestra coi balaustrini", "Window with Balusters", "Finestra chî balaustrini"), parts=BAY[:8], sound="stone", hard=2.5),
    "arco_hotel": dict(names=("Vetrina ad arco ribassato", "Low Arched Shop Window", "Vitrina a arcu vasciu"), parts=BAY, sound="stone", hard=2.5),
    "finestra_governo": dict(names=("Finestra col timpano", "Pedimented Window", "Finestra cû tìmpanu"), parts=WIDE[:18], sound="stone", hard=2.5),
    "finestrella_governo": dict(names=("Finestrella del palazzo", "Small Palace Window", "Finistredda dû palazzu"), parts=WIDE[:9], sound="stone", hard=2.5),
    "finestra_lucatelli": dict(names=("Finestra barocca di tufo", "Baroque Tufa Window", "Finestra barocca di tufu"), parts=WIDE[:24], sound="stone", hard=2.5),
    "portale_lucatelli": dict(names=("Portale con le colonne", "Portal with Columns", "Purtali chî culonni"), parts=WIDE[:18], sound="stone", hard=2.5),
    "colonne_lucatelli": dict(names=("Colonne gemelle di marmo grigio", "Twin Columns of Grey Marble", "Culonni gemelli di màrmaru griciu"), parts=[(x, y, 0) for y in range(6) for x in (0, 1)], sound="stone", hard=2.5),
    "balcone_lucatelli": dict(names=("Balcone di ferro del portale", "Iron Balcony over the Portal", "Barcuni di ferru dû purtali"), parts=WIDE[:21], sound="stone", hard=2.5),
    "finestrella_lucatelli": dict(names=("Finestrella con la grata", "Little Barred Window", "Finistredda câ grata"), parts=TALL, sound="stone", hard=2.5),
    "portone_lucatelli": dict(names=("Portone dei magazzini", "Door of the Stores", "Purtuni dî magazzina"), parts=WIDE[:18], sound="stone", hard=2.5),
    "finestra_chiara": dict(names=("Finestra col timpano nel giallo", "Pedimented Window in Yellow", "Finestra cû tìmpanu ntô giarnu"), parts=WIDE[:15], sound="stone", hard=2.5),
    "finestra_chiara_alta": dict(names=("Finestra con l'avvolgibile", "Window with a Roller Blind", "Finestra cû avvurgìbbili"), parts=WIDE[:12], sound="stone", hard=2.5),
    "vetrina_chiara": dict(names=("Vetrina nel bugnato", "Shop Window in the Ashlar", "Vitrina ntô bugnatu"), parts=WIDE[:15], sound="stone", hard=2.5),
    # Via Garibaldi, the Rua Nova: three palaces from their photographs, and the arch of the bishop's palace
    "trifora_rua": dict(names=("Trifora di Via Garibaldi", "Three-light Window of Via Garibaldi", "Trìfura di Via Garibbaldi"), parts=[(x, y, 0) for y in range(5) for x in range(2)], sound="stone", hard=2.5),
    "portale_rua": dict(names=("Portale con l'arco dentato", "Portal with a Toothed Arch", "Purtali cu l'arcu dintatu"), parts=[(x, y, 0) for y in range(6) for x in range(4)], sound="stone", hard=2.5),
    "arco_rua": dict(names=("Arco con la porta a vetri", "Arch with a Glass Door", "Arcu câ porta a vitru"), parts=[(x, y, 0) for y in range(5) for x in range(2)], sound="stone", hard=2.5),
    "monofora_rua": dict(names=("Monofora di tufo", "Narrow Tufa Window", "Munòfura di tufu"), parts=[(x, y, 0) for y in range(3) for x in range(1)], sound="stone", hard=2.5),
    "zoccolo_rua": dict(names=("Zoccolo a sedile", "Seat-like Plinth", "Zòcculu a sidili"), sound="stone", hard=2.5),
    "marcapiano_rua": dict(names=("Marcapiano di pietra", "Stone String Course", "Marcachianu di petra"), sound="stone", hard=2.5),
    "portale_milo": dict(names=("Portale con la maschera", "Portal with a Mask", "Purtali câ màschira"), parts=[(x, y, 0) for y in range(6) for x in range(4)], sound="stone", hard=2.5),
    "balcone_milo": dict(names=("Balcone con lo stemma", "Balcony with a Coat of Arms", "Barcuni cû stemma"), parts=[(x, y, 0) for y in range(6) for x in range(4)], sound="stone", hard=2.5),
    "finestra_milo": dict(names=("Finestra col timpano spezzato", "Window with a Broken Gable", "Finestra cû tìmpanu spizzatu"), parts=[(x, y, 0) for y in range(6) for x in range(2)], sound="stone", hard=2.5),
    "arco_milo": dict(names=("Arco con la porta verde", "Arch with a Green Door", "Arcu câ porta virdi"), parts=[(x, y, 0) for y in range(5) for x in range(2)], sound="stone", hard=2.5),
    "marcapiano_milo": dict(names=("Marcapiano di tufo", "Tufa String Course", "Marcachianu di tufu"), sound="stone", hard=2.5),
    "portale_morana": dict(names=("Portale coi pilastri", "Portal with Pillars", "Purtali chî pilastri"), parts=[(x, y, 0) for y in range(6) for x in range(4)], sound="stone", hard=2.5),
    "balcone_morana": dict(names=("Balcone coi putti", "Balcony with Putti", "Barcuni chî puttini"), parts=[(x, y, 0) for y in range(6) for x in range(4)], sound="stone", hard=2.5),
    "rilievo_morana": dict(names=("Rilievo con la regina", "Relief of a Queen", "Rilevu câ riggina"), parts=[(x, y, 0) for y in range(6) for x in range(2)], sound="stone", hard=2.5),
    "rilievo_morana_b": dict(names=("Rilievo con la regina velata", "Relief of a Veiled Queen", "Rilevu câ riggina vilata"), parts=[(x, y, 0) for y in range(6) for x in range(2)], sound="stone", hard=2.5),
    "bifora_morana": dict(names=("Finestra gemella", "Twin Window", "Finestra gemella"), parts=[(x, y, 0) for y in range(4) for x in range(4)], sound="stone", hard=2.5),
    "timpano_morana": dict(names=("Timpano con le figure distese", "Pediment with Lying Figures", "Tìmpanu chî fiuri stinnuti"), parts=[(x, y, 0) for y in range(3) for x in range(6)], sound="stone", hard=2.5),
    "finestra_morana": dict(names=("Finestra con le persiane marroni", "Window with Brown Shutters", "Finestra chî pirsiani marruni"), parts=[(x, y, 0) for y in range(6) for x in range(2)], sound="stone", hard=2.5),
    "finestra_morana_alta": dict(names=("Finestra dell'ultimo piano", "Top Floor Window", "Finestra di l'ùrtimu chianu"), parts=[(x, y, 0) for y in range(4) for x in range(2)], sound="stone", hard=2.5),
    "porta_morana": dict(names=("Porta in cornice chiara", "Door in a Pale Frame", "Porta nta curnici chiara"), parts=[(x, y, 0) for y in range(5) for x in range(2)], sound="stone", hard=2.5),
    "marcapiano_morana": dict(names=("Marcapiano chiaro", "Pale String Course", "Marcachianu chiaru"), sound="stone", hard=2.5),
    "arco_vescovado": dict(names=("Arco del Vescovado", "Arch of the Bishop's Palace", "Arcu dû Viscuvatu"), parts=[(x, y, 0) for y in range(3) for x in range(5)], sound="stone", hard=2.5),
    "loggia_vescovado": dict(names=("Loggia del Vescovado", "Gallery of the Bishop's Palace", "Loggia dû Viscuvatu"), parts=[(x, y, 0) for y in range(4) for x in range(5)], sound="stone", hard=2.5),
    "grata_dogana": dict(names=("Finestra ad arco con la grata", "Barred Arched Window", "Finestra a arcu câ grata"), parts=WIDE[:15], sound="stone", hard=2.5),
    "portone_dogana": dict(names=("Portone nel bugnato", "Door in the Ashlar", "Purtuni ntô bugnatu"), parts=WIDE[:15], sound="stone", hard=2.5),
    "finestra_dogana": dict(names=("Finestra nei mattoni con le ante", "Shuttered Brick Window", "Finestra ntê mattuna chî pirsiani"), parts=WIDE[:21], sound="stone", hard=2.5),
    "finestra_dogana_bianca": dict(names=("Finestra con l'archetto", "Window under a Little Arch", "Finestra cu l'architeddu"), parts=WIDE[:21], sound="stone", hard=2.5),
    "stemma_dogana": dict(names=("Stemma con le volute", "Arms between Scrolls", "Stemma chî voluti"), parts=WIDE[:9], sound="stone", hard=2),
    "scritta_dogana": dict(names=("Scritta nella pietra", "Inscription in Stone", "Scritta ntâ petra"), parts=[(0, 0, 0), (1, 0, 0), (2, 0, 0), (3, 0, 0)], sound="stone", hard=2),
    "finestra_questura": dict(names=("Finestra a feritoia", "Slit Window", "Finestra a filagna"), parts=TALL, sound="stone", hard=2),
    "finestra_governo_bassa": dict(names=("Finestra nel bugnato", "Ashlar Window", "Finestra ntô bugnatu"), parts=WIDE[:15], sound="stone", hard=2.5),
    "grata_governo": dict(names=("Finestra con la grata", "Barred Ashlar Window", "Finestra câ grata"), parts=WIDE[:15], sound="stone", hard=2.5),
    "portone_governo": dict(names=("Portone monumentale", "Monumental Doorway", "Purtuni munumintali"), parts=WIDE[:21], sound="wood", hard=3),
    "scritta_stazione": dict(names=("Scritta della stazione", "Station Sign", "Scritta dâ stazzioni"), parts=LONG, sound="metal", soft=True),
    "palma_vaso": dict(names=("Palma nana in vaso", "Potted Dwarf Palm", "Giummarra ntâ grasta"), parts=TALL, sound="stone", shape=[3.4, 0, 3.4, 12.6, 24, 12.6]),
    "vaso_basilico": dict(names=("Vasetto di basilico", "Pot of Basil", "Grasta di basilicò"), sound="stone", hard=0.4, shape=[5.3, 0, 5.3, 10.7, 12, 10.7]),
    "edicola_votiva": dict(names=("Edicola votiva", "Wayside Shrine", "Fiuredda"), sound="stone", hard=1.5, light=6),
    "zerbino": dict(names=("Zerbino", "Doormat", "Stuina"), sound="wool", hard=0.3, soft=True),
    "lenzuolo": dict(names=("Lenzuolo bianco al balcone", "White Sheet on a Balcony", "Linzolu jancu ô barcuni"), sound="wool", hard=0.3, soft=True),
    "scivolo": dict(names=("Scivolo", "Slide", "Sciddicaloru"), parts=[(0, 0, 0), (0, 0, 1), (0, 0, 2), (0, 1, 0)], sound="metal", hard=1.5,
                    shape=[[3, 0, 4, 13, 16, 14], [3.6, 0, 0, 12.4, 13, 16], [3.6, 0, 0, 12.4, 6, 16], [3, 0, 4, 13, 4.4, 14]]),
    "altalena": dict(names=("Altalena", "Swings", "Vòzzica"), parts=[(x, y, 0) for y in (0, 1, 2) for x in (0, 1, 2)], sound="metal", hard=1.5),
    "dondolo": dict(names=("Tonno a molla", "Tuna Spring Rider", "Tunnu a molla"), sound="wool", hard=1, seat=15.4),
    # the beaches (section 4.7)
    "ombrellone_lido": dict(names=tinted("Ombrellone da spiaggia", "Beach Umbrella", "Umbrilluni di mari", CANVAS), parts=POST, paints=("telo_lido", list(CANVAS)), sound="wool", hard=0.6,
                            made="ombrellone", shape=[7, 0, 7, 9, 40, 9]),
    "lettino": dict(names=tinted("Lettino da spiaggia", "Sunbed", "Littinu di mari", CANVAS), parts=DEEP, paints=("telo_lido", list(CANVAS)), sound="wool", hard=0.6, seat=5.2),
    "sdraio": dict(names=tinted("Sedia a sdraio", "Deck Chair", "Seggia a sdraiu", CANVAS), paints=("telo_lido", list(CANVAS)), sound="wood", hard=0.6, seat=6, shape=[3, 0, 2, 13, 14, 14]),
    "cabina_lido": dict(names={"azzurra": ("Cabina azzurra del lido", "Blue Bathing Hut", "Cabbina cilesti dû lidu"), "gialla": ("Cabina gialla del lido", "Yellow Bathing Hut", "Cabbina gialla dû lidu"),
                               "verde": ("Cabina verde del lido", "Green Bathing Hut", "Cabbina virdi dû lidu")}, parts=POST, paints=("cabina", ["azzurra", "gialla", "verde"]), sound="wood", hard=1.5),
    "pedana_lido": dict(names=("Passerella di doghe", "Beach Boardwalk", "Passarella di lignu"), sound="wood", hard=0.6, walk=True),
    "torretta_bagnino": dict(names=("Torretta del bagnino", "Lifeguard Chair", "Turritta dû bagninu"), parts=POST, sound="wood", hard=1.5),
    "pattino_salvataggio": dict(names=("Pattino di salvataggio", "Rescue Rowing Boat", "Pàttinu di salvataggiu"), parts=[(x, 0, z) for z in (0, 1, 2) for x in (0, 1)], sound="wood", hard=1.5,
                                shape=[4, 0, -31, 28, 8, 14]),
    "doccia_lido": dict(names=("Doccia della spiaggia", "Beach Shower", "Duccia dâ spiaggia"), parts=POST, sound="metal", hard=1.5, made="doccia", shape=[7, 0, 10, 9, 38, 12.6]),
    "bandiera_mare_bianca": dict(names=("Bandiera bianca, mare calmo", "White Flag, Calm Sea", "Bannera janca, mari carmu"), parts=MAST, sound="wool", hard=0.8, shape=[7, 0, 7, 9, 60, 9]),
    "bandiera_mare_rossa": dict(names=("Bandiera rossa, mare grosso", "Red Flag, Rough Sea", "Bannera russa, mari grossu"), parts=MAST, sound="wool", hard=0.8, shape=[7, 0, 7, 9, 60, 9]),
    "telo_mare": dict(names={"righe": ("Telo da mare a righe", "Striped Beach Towel", "Tuvagghia di mari a righi"), "onde": ("Telo da mare con le onde", "Wave Beach Towel", "Tuvagghia di mari cu l'unni"),
                             "sole": ("Telo da mare con il sole", "Sun Beach Towel", "Tuvagghia di mari cu lu suli"), "pesci": ("Telo da mare con i pesci", "Fish Beach Towel", "Tuvagghia di mari chî pisci")},
                      paints=("telo_mare", ["righe", "onde", "sole", "pesci"]), sound="wool", hard=0.2, soft=True, seat=0.6, shape=[3, 0, 0, 13, 0.6, 15]),
    "castello_sabbia": dict(names=("Castello di sabbia", "Sand Castle", "Casteddu di rina"), sound="wool", hard=0.2, soft=True, shape=[2, 0, 2, 14, 8, 14]),
    "canestro": dict(names=("Canestro da basket", "Basketball Stand", "Canestru dû baschet"), parts=[(0, 0, 0), (0, 1, 0), (0, 2, 0), (0, 3, 0)], sound="metal", hard=2),
    "porta_calcetto": dict(names=("Porta da calcetto", "Five-a-side Goal", "Porta dû calcettu"), parts=[(x, y, 0) for y in (0, 1) for x in (0, 1, 2)], sound="metal", hard=2,
                           walk=True),
    "riga_campo": dict(names=("Riga del campo", "Pitch Line", "Riga dû campu"), sound="stone", soft=True),
    "riga_campo_angolo": dict(names=("Angolo del campo", "Pitch Corner Line", "Angulu dû campu"), sound="stone", soft=True),
    "riga_campo_t": dict(names=("Riga di metà campo", "Halfway Line Joint", "Riga di menzu campu"), sound="stone", soft=True),
    "triangolo_emergenza": dict(names=("Triangolo di emergenza", "Warning Triangle", "Triangulu d’emergenza"), sound="metal", soft=True),
    "fiocco_rosa": dict(names=("Fiocco rosa", "Pink Birth Bow", "Ciocca rosa"), sound="wool", soft=True),
    "fiocco_azzurro": dict(names=("Fiocco azzurro", "Blue Birth Bow", "Ciocca celesti"), sound="wool", soft=True),
    "scatolone": dict(names=("Scatolone del trasloco", "Moving Box", "Scatuluni dô traslocu"), sound="wool", hard=0.4, shape=[2, 0, 2, 14, 10, 14]),
    "colonnina_carburante": dict(names=("Colonnina del carburante", "Fuel Pump", "Culunnina dâ benzina"), parts=TALL, sound="metal", hard=2.0,
                                 shape=[0.5, 0, 2, 15.5, 27.4, 14]),
    "cartello_affitto": dict(names=("Cartello di affitto del capannone", "Warehouse For-Rent Sign", "Cartellu d'affittu dû capannuni"), parts=LONG, sound="metal", hard=1.0,
                             shape=[1, 0, 6.5, 31, 29, 8.5]),
    "cassetta_postale": dict(names=("Cassetta postale", "Letterbox", "Cascetta dâ posta"), parts=TALL, sound="metal", hard=2.0, shape=[3, 0, 4, 13, 25.4, 12]),
    "armadietto_ritiri": dict(names=("Armadietto dei ritiri", "Parcel Locker", "Armadiettu dî pacchi"), parts=BIG, sound="metal", hard=3.0, light=4,
                              shape=[0, 0, 3.4, 32, 30.5, 13.6]),
    "stazione_bici": dict(names=("Stazione delle bici a noleggio", "Bike Sharing Station", "Stazzioni dî bici a nolu"), parts=TALL, sound="metal", hard=2.0, light=3,
                          shape=[3, 0, 4, 13, 29.4, 12]),
    "stallo_monopattini": dict(names=("Stallo dei monopattini", "Scooter Stall Sign", "Stallu dî monopattini"), parts=TALL, sound="metal", hard=1.5, shape=[5, 0, 5, 11, 30, 11]),
    "varco_ztl": dict(names=("Varco della ZTL", "ZTL Gate", "Varcu dâ ZTL"), parts=TALL, sound="metal", hard=2.0, light=4, shape=[3, 0, 0, 13, 30, 10]),
    "semaforo_mobile": dict(names=("Semaforo mobile da cantiere", "Mobile Traffic Light", "Simàfuru di cantieri"), parts=POST, sound="metal", hard=1.5, made="semaforo",
                            shape=[[1.6, 0, 3.4, 14.4, 16, 14.6], [6.6, 0, 6.6, 9.4, 16, 9.4], [3.4, 0, 1.2, 12.6, 14, 7.6]]),
    "cartello_alternato": dict(names=("Cartello del senso alternato", "Alternating Traffic Sign", "Cartellu dû sensu alternatu"), parts=TALL, sound="metal", hard=0.8, shape=[1, 0, 6.6, 15, 31, 10.4]),
    "tubi_cantiere": dict(names=("Tubi dell'acqua in catasta", "Stacked Water Pipes", "Tubbi di l'acqua a catasta"), parts=LONG, sound="wood", hard=1.0, shape=[0, 0, 0.8, 32, 10.4, 15.2]),
    # the bad weather in the streets of the province (phase 20 [PV-5, PV-7, PV-40])
    "sacchi_sabbia": dict(names=("Sacchi di sabbia", "Sandbags", "Sacchi di rina"), sound="wool", hard=0.6, shape=[0, 0, 2, 16, 12, 15]),
    "cartello_strada_chiusa": dict(names=("Cartello di strada chiusa", "Road Closed Sign", "Cartellu di strata chiusa"), parts=TALL, sound="metal", hard=0.8, shape=[1, 0, 6.6, 15, 31, 10.4]),
    "cartello_pericolo": dict(paints=("cartello_pericolo", ["frana", "allagata", "cedimento"]), names={"frana": ("Cartello di frana", "Landslide Sign", "Cartellu di sdirrubbu"),
                              "allagata": ("Cartello di strada allagata", "Flooded Road Sign", "Cartellu di strata allagata"), "cedimento": ("Cartello di fondo ceduto", "Collapsed Road Sign", "Cartellu di strata cidduta")},
                              parts=TALL, sound="metal", hard=0.8, shape=[1, 0, 6.6, 15, 31, 10.4]),
    "masso_frana": dict(names=("Masso di frana", "Landslide Boulder", "Màzzacanu di sdirrubbu"), sound="stone", hard=2.0, shape=[1, 0, 1, 15, 12, 15]),
    "acqua_alta": dict(names=("Acqua sulla strada", "Water on the Road", "Acqua nta strata"), sound="wool", hard=0.1, soft=True),
    "bobina_cavo": dict(names=("Bobina di cavo", "Cable Drum", "Bubbina di cavu"), sound="wood", hard=1.0, shape=[1.4, 0, 0, 14.6, 20.8, 16]),
    "scala_loculi": dict(names=("Scala dei loculi", "Niche Ladder", "Scala dî loculi"), parts=TALL, sound="metal", hard=1.0, shape=[1, 0, 1, 15, 31, 15]),
    "innaffiatoio": dict(names=("Annaffiatoio", "Watering Can", "Abbivirature"), sound="metal", hard=0.4, shape=[5, 0, 5, 15, 9, 11]),
    "lumino_votivo": dict(names=("Lumino votivo", "Votive Lamp", "Luminu"), sound="glass", hard=0.3, light=6, shape=[6, 0, 6, 10, 6, 10]),
    "rami_potati": dict(names=("Rami potati", "Pruned Branches", "Rami putati"), sound="wood", hard=0.4, soft=True, shape=[0, 0, 0, 16, 8, 16]),
    "divieto_pulizia": dict(names=("Divieto di sosta per la pulizia delle strade", "Street Cleaning No-Parking Sign", "Divietu di posteggiu pâ pulizzìa dî strati"), parts=TALL,
                            sound="metal", hard=1.0, shape=[3, 0, 3, 13, 27, 13]),
    "serbatoio_piccolo": dict(names=("Serbatoio da 500 litri", "500-Litre Water Tank", "Sirbatoiu di 500 litri"), sound="wood", hard=1.0, shape=[1, 0, 1, 15, 15, 15]),
    "serbatoio_medio": dict(names=("Serbatoio da 1000 litri", "1000-Litre Water Tank", "Sirbatoiu di 1000 litri"), parts=TALL, sound="wood", hard=1.2, shape=[0, 0, 0, 16, 25, 16]),
    "serbatoio_grande": dict(names=("Serbatoio da 2000 litri", "2000-Litre Water Tank", "Sirbatoiu di 2000 litri"), parts=LONG, sound="wood", hard=1.4, shape=[0, 0, 0, 32, 19, 16]),
    "autoclave": dict(names=("Autoclave", "Pressure Pump", "Autoclavi"), sound="metal", hard=1.5, shape=[1, 0, 2, 15, 15, 14]),
    "mastello_adesivo": dict(names=("Mastello con l'adesivo giallo", "Bin with a Yellow Sticker", "Mastedda cu l'adesivu giallu"), paints=("mastello", ["marrone", "giallo", "azzurro", "verde", "grigio"]),
                             sound="wool", hard=0.5),
    "sacco_nero": dict(names=("Sacco della spazzatura", "Rubbish Bag", "Saccu dâ munnizza"), sound="wool", hard=0.3, soft=True, shape=[4, 0, 4, 12, 10, 12]),
    "sacchi_neri": dict(names=("Sacchi della spazzatura", "Rubbish Bags", "Sacchi dâ munnizza"), sound="wool", hard=0.3, soft=True, shape=[1, 0, 1, 15, 10, 15]),
    "ingombranti": dict(names=("Ingombranti abbandonati", "Abandoned Bulky Waste", "Ngummranti abbannunati"), sound="wood", hard=0.8, shape=[1, 0, 2, 15, 15, 14]),
    "cartello_rifiuti": dict(names=("Cartello di divieto di abbandono rifiuti", "No Dumping Sign", "Cartellu di divietu di jttari munnizza"), parts=TALL, sound="metal", hard=1.5,
                             shape=[3, 0, 7, 13, 30, 9]),
    "friggitrice_panelle": dict(names=("Friggitrice delle panelle", "Panelle Fryer", "Friggitrici dî panelli"), sound="metal", hard=2.5, shape=[1, 0, 2, 15, 12, 14]),
    "pentolone_panelle": dict(names=("Pentolone dell’impasto di ceci", "Pot of Chickpea Batter", "Pignatuni di l’mpastu di ciciri"), sound="metal", hard=2, shape=[2, 0, 2, 14, 13, 14]),
    "tavola_panelle": dict(names=("Tavola di marmo delle panelle", "Marble Table of Panelle", "Tàvula di màrmuru dî panelli"), sound="stone", hard=2.5, shape=[0, 0, 0, 16, 14, 16]),
    "pila_scatoloni": dict(names=("Pila di scatoloni del trasloco", "Stack of Moving Boxes", "Pila di scatuluna dô traslocu"), sound="wool", hard=0.4, shape=[1, 0, 1, 15, 15, 15]),
    "scatolone_aperto": dict(names=("Scatolone aperto con i libri", "Open Box of Books", "Scatuluni rapertu chî libbra"), sound="wool", hard=0.4, shape=[2, 0, 2, 14, 9, 14]),
}


def blocks(name):
    """The blocks a model makes: (id, paint or None)."""
    paints = PIECES[name].get("paints")
    return [(name, None)] if not paints else [(name + "_" + p, p) for p in paints[1]]


def names(name, paint):
    """The names of a block in the three languages, its paint where each language wants it."""
    if isinstance(PIECES[name]["names"], dict):
        return PIECES[name]["names"][paint]
    it, en, scn = PIECES[name]["names"]
    if paint is None:
        return it, en, scn
    a, b, c = COLOURS[paint]
    a, c = FORMS.get(PIECES[name].get("form"), {}).get(paint, (a, c))
    return it + " " + a, b + " " + en, scn + " " + c
