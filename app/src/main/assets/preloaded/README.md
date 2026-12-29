# Bundled recipes (all nine recipe types)

Lux ships preloaded recipes from `app/src/main/assets/`. All nine recipe types have their own config file in this folder:

| File | Recipe kind | Default section |
| --- | --- | --- |
| `pizza_recipes.json` | `PIZZA` | none — use `sectionIds` on each recipe |
| `drink_recipes.json` | `DRINK` | `drinks` |
| `bakery_recipes.json` | `BAKERY` | `bakery` |
| `food_recipes.json` | `FOOD` | `food` |
| `dough_recipes.json` | `DOUGH` | `dough` |
| `ingredient_recipes.json` | `INGREDIENT` | `ingredients` |
| `dessert_recipes.json` | `DESSERT` | `desserts` |
| `starter_recipes.json` | `STARTER` | `starters` |
| `side_dish_recipes.json` | `SIDE_DISH` | `side_dishes` |

Add entries to the `recipes` array in the matching file, then rebuild the app (`./gradlew :app:assembleRelease` or `:app:assembleDebug`). The files are packaged into the APK and merged with `recipes_seed.json` when the app syncs preloaded recipes on launch. Any change to any of these files changes the combined seed fingerprint, so the app re-syncs automatically on the next launch after an update. User-created recipes, bookmarks, notes and history are preserved.

`recipes_seed.json` now defines the shared pizza sections (`recommended`, `quick_bake`, `easy_options`, `weekend_favorites`) and has an empty `recipes` array. It can still hold legacy recipes if needed, but all nine types have a config file here.

Preloaded recipes are read-only in the app: they do not show the Edit button and do not appear in My Recipes. Users can still open, scale, bookmark, add notes, and see them in History.

## PIZZA, DRINK and BAKERY configs

These three files use the full recipe schema. Each recipe object needs:

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | string | yes | Unique across all preloaded recipes. Do not start with `user_`. |
| `name` | string | yes | Shown on cards and pages. |
| `imageRef` | string | yes | Card/header image. Use `placeholder://pizza`, `placeholder://drink`, `placeholder://bakery`, or `file:///android_asset/images/<file>`. |
| `difficulty` | `EASY` / `NORMAL` / `HARD` | yes | |
| `cookTimeMinutes` | int | yes | Total time shown on cards. |
| `description` | string | no | Short description under the title. |
| `heroImageRef` | string | no | Optional large header image. Falls back to `imageRef`. |
| `prepMinutes` | int | no | Prep time. For pizza, null means `cookTimeMinutes - bakeMinutes`. |
| `tips` | string | no | Tips card text. |
| `sortOrder` | int | no | Order inside sections/lists (lower first). |
| `heroRank` | int | no | Optional hero carousel rank. |
| `sectionIds` | string[] | no | Sections this recipe belongs to. For pizza this is how you place it in `recommended`, `quick_bake`, `easy_options`, `weekend_favorites`, etc. |
| `kind` | string | no | Ignored — the loader sets the kind from the file. |
| `isPreloaded`, `isUserCreated`, `createdAt`, `updatedAt` | — | no | Ignored — the loader sets preloaded flags. |

Each file also has an optional `section` object:

```json
"section": {
  "id": "drinks",
  "titleKey": "section_drinks",
  "sortOrder": 5,
  "showOnHome": false,
  "showOnRecipes": true
}
```

- For `drink_recipes.json` the default section is `drinks` (sortOrder 5).
- For `bakery_recipes.json` the default section is `bakery` (sortOrder 6).
- For `pizza_recipes.json` there is no default section. If you add a `section`, its id is added to every pizza recipe in that file and the section is created if missing. Normally you just use `sectionIds` on each pizza recipe.

A section is only added when its config has at least one valid recipe. Existing sections from `recipes_seed.json` are not duplicated.

### PIZZA payload (`pizza_recipes.json`)

A pizza recipe requires both `dough` and `pizza`. Recipes missing either are skipped and logged.

`dough`:

```json
{
  "formula": {
    "flours": [{ "name": "Bread flour", "percentOfTotalFlour": 100 }],
    "waterBakerPercent": 62,
    "saltBakerPercent": 2.5,
    "yeastBakerPercent": 0.5,
    "extras": [{ "name": "Olive oil", "bakerPercent": 1.5 }],
    "fermentation": {
      "roomTemperatureHours": 2,
      "coldFermentHoursMin": 24,
      "coldFermentHoursMax": 72,
      "note": "Keep covered and cold."
    }
  },
  "thickness": "REGULAR",
  "steps": [
    { "order": 1, "text": "Mix the flour, salt and yeast." },
    { "order": 2, "text": "Rest.", "timerSeconds": 600 }
  ],
  "glutenFreeFormula": { "...": "same shape as formula, optional" }
}
```

- `formula` is required; `waterBakerPercent`, `saltBakerPercent`, `yeastBakerPercent` are required inside it.
- `thickness`: `THIN`, `REGULAR`, `THICK` (default `REGULAR`).
- `steps`: `order`, `text`, optional `timerSeconds`.
- `glutenFreeFormula`: optional, same shape as `formula`.

`pizza`:

```json
{
  "referenceDiameterCm": 30.48,
  "sauce": {
    "name": "Simple tomato sauce",
    "gramsPerPizza": 90,
    "ingredients": [
      { "name": "Tomato passata", "grams": 90 },
      { "name": "Fine sea salt", "grams": 1, "note": "optional note", "unit": "G" }
    ],
    "steps": [{ "order": 1, "text": "Stir together." }]
  },
  "toppings": [
    {
      "name": "Fior di latte",
      "gramsPerPizza": 100,
      "preparation": "Torn into pieces",
      "optional": false,
      "unit": "G"
    }
  ],
  "assemblySteps": [
    { "order": 1, "text": "Stretch the dough." }
  ],
  "baking": {
    "surface": "Pizza steel or stone",
    "preheatTempC": 260,
    "bakeTempC": 260,
    "bakeSeconds": 90,
    "notes": "Bake until charred in spots.",
    "preheatMinutes": 45,
    "bakeMinutes": 2
  }
}
```

- `baking` is required; `preheatTempC`, `bakeTempC`, `bakeSeconds` are required inside it.
- `unit` on sauce ingredients/toppings: `"LEAVES"` counts pieces per pizza; null or `"G"` means grams.
- `toppings[].optional` defaults to false.

The 201 pizzas in `pizza_recipes.json` are working examples of every field.

### DRINK payload (`drink_recipes.json`)

A drink recipe requires a `drink` object. Recipes missing it are skipped and logged.

```json
{
  "id": "preloaded_example_drink",
  "name": "EXAMPLE DRINK",
  "description": "Short description.",
  "imageRef": "placeholder://drink",
  "difficulty": "EASY",
  "cookTimeMinutes": 5,
  "prepMinutes": 5,
  "tips": "Serve cold.",
  "sortOrder": 1,
  "drink": {
    "category": "COCKTAIL",
    "alcoholic": true,
    "strengthPercent": 30,
    "prepMinutes": 5,
    "glasses": 1,
    "ingredients": [
      { "name": "Gin", "amount": 60, "unit": "MILLILITER", "group": "Drink" },
      { "name": "Ice cubes", "amount": 8, "unit": "PIECE", "group": "To finish" }
    ],
    "method": "STIR",
    "glassType": "Martini glass",
    "garnish": "Lemon twist or olive",
    "steps": [
      { "order": 1, "text": "Chill the glass." },
      { "order": 2, "text": "Stir and strain." }
    ]
  }
}
```

- `category`: `COCKTAIL`, `MILKSHAKE`, `SMOOTHIE`, `OTHER`.
- `alcoholic`: boolean; `strengthPercent`: optional int 0–100.
- `glasses`: number of glasses the recipe makes.
- `ingredients`: `name`, `amount`, `unit` (`GRAM`, `MILLILITER`, `LITER`, `TEASPOON`, `PIECE`, `OUNCE`), optional `group`.
- `method`: `SHAKE`, `STIR`, `BLEND`, `BUILD`.
- `steps`: `order`, `text`, optional `timerSeconds`.

The 228 drinks in `drink_recipes.json` are working examples.

### BAKERY payload (`bakery_recipes.json`)

A bakery recipe requires a `bakery` object. Recipes missing it are skipped and logged.

```json
{
  "id": "preloaded_example_cake",
  "name": "EXAMPLE CAKE",
  "description": "Short description.",
  "imageRef": "placeholder://bakery",
  "difficulty": "NORMAL",
  "cookTimeMinutes": 60,
  "prepMinutes": 25,
  "tips": "Cool before icing.",
  "sortOrder": 1,
  "bakery": {
    "category": "CAKE",
    "scaleMode": "PAN_SIZE",
    "panSizeCm": 20,
    "prepMinutes": 25,
    "bakeMinutes": 35,
    "timeKind": "COOL",
    "timeMinutes": 60,
    "ingredients": [
      { "name": "Flour", "amount": 200, "unit": "GRAM", "group": "Dry" },
      { "name": "Eggs", "amount": 2, "unit": "PIECE", "group": "Wet" }
    ],
    "oven": {
      "tempC": 175,
      "preheatMinutes": 15,
      "shelf": "Middle shelf",
      "notes": "Larger pans may need longer."
    },
    "storage": "Covered, 3 days at room temperature.",
    "steps": [
      { "order": 1, "text": "Heat the oven and line the pan." },
      { "order": 2, "text": "Mix and bake." }
    ]
  }
}
```

- `category`: `CAKE`, `BREAD`, `PASTRY`, `COOKIES`.
- `scaleMode`: `PAN_SIZE` (uses `panSizeCm`) or `PIECES` (uses `pieces`).
- `timeKind`: `RISE` or `COOL`; `timeMinutes`: minutes for that stat.
- `ingredients`: `name`, `amount`, `unit`, optional `group`.
- `oven`: `tempC`, `preheatMinutes`, `shelf`, optional `notes`.
- `steps`: `order`, `text`, optional `timerSeconds`.

The 226 bakery recipes in `bakery_recipes.json` are working examples.

## FOOD, DOUGH, INGREDIENT, DESSERT, STARTER and SIDE_DISH configs

These six files use a simpler, flat schema. Common recipe fields:

| Field | Type | Required | Notes |
| --- | --- | --- | --- |
| `id` | string | yes | Unique across all preloaded recipes. Do not start with `user_`. |
| `name` | string | yes | Shown on cards and pages. |
| `description` | string | no | Short description under the title. |
| `imageRef` | string | no | Defaults to a gradient placeholder (`placeholder://food`, `placeholder://dough`, `placeholder://ingredient`). Use `file:///android_asset/images/<file>` for an image in `app/src/main/assets/images/`. |
| `heroImageRef` | string | no | Optional large header image. Falls back to `imageRef`. |
| `difficulty` | `EASY` / `NORMAL` / `HARD` | no | Default `EASY`. |
| `prepMinutes` | int | no | Prep time in minutes. Default 0. |
| `tips` | string | no | Tips card text. |
| `sortOrder` | int | no | Order inside sections/lists (lower first). |
| `heroRank` | int | no | Optional hero carousel rank. |
| `sectionIds` | string[] | no | Extra sections to include this recipe in. The type's own section is added automatically. |
| `ingredients` | array | no | `{ "name": "...", "amount": 250, "unit": "GRAM" }`. Unit defaults to `GRAM`; values: `GRAM`, `MILLILITER`, `LITER`, `TEASPOON`, `PIECE`, `OUNCE`. |
| `steps` | array | no | `{ "text": "...", "timerMinutes": 5 }`. `timerMinutes` is optional. |

### FOOD config (`food_recipes.json`)

Extra fields per recipe:

| Field | Type | Default | Notes |
| --- | --- | --- | --- |
| `cookMinutes` | int | 0 | Shown as COOK time. Total `cookTimeMinutes = prepMinutes + cookMinutes`. |
| `meal` | `STARTER` / `MAIN` / `SIDE` / `DESSERT` / `SNACK` / `SOUP` / `DRINK` | `MAIN` | `DRINK` is legacy; prefer `SOUP` or the DRINK recipe type. |
| `servings` | int | 4 | |
| `dough` | object | omitted | Optional "Add Dough" block. |
| `oven` | object | omitted | Optional oven settings. |

`dough` object:

```json
{
  "mode": "DOUGH_MAKER",
  "balls": 4,
  "ballWeightG": 250,
  "rows": []
}
```

- `mode`: `DOUGH_MAKER` (uses `balls` + `ballWeightG` and calculates flour/water/yeast/salt/sugar/olive oil) or `MY_OWN` (uses `rows` as ingredient lines).
- `balls` (default 4), `ballWeightG` (default 250)
- `rows`: array of ingredient entries (used when `mode` is `MY_OWN`)

`oven` object (FOOD and DOUGH):

```json
{ "tempC": 250, "preheatMinutes": 30, "surface": "STONE" }
```

- `tempC` (int, default 260)
- `preheatMinutes` (int, default 45)
- `surface`: `STONE`, `STEEL`, `PAN` (default `STONE`)

If `oven` is omitted, the recipe has no oven card.

Example:

```json
{
  "version": 1,
  "section": {
    "id": "food",
    "titleKey": "section_food",
    "sortOrder": 7,
    "showOnHome": false,
    "showOnRecipes": true
  },
  "recipes": [
    {
      "id": "preloaded_garlic_bread",
      "name": "GARLIC BREAD",
      "description": "Crisp edges, soft middle, plenty of garlic butter.",
      "imageRef": "placeholder://food",
      "difficulty": "EASY",
      "prepMinutes": 15,
      "cookMinutes": 20,
      "tips": "Serve hot.",
      "meal": "SIDE",
      "servings": 4,
      "ingredients": [
        { "name": "Bread", "amount": 1, "unit": "PIECE" },
        { "name": "Butter", "amount": 60, "unit": "GRAM" }
      ],
      "dough": { "mode": "DOUGH_MAKER", "balls": 4, "ballWeightG": 250 },
      "oven": { "tempC": 250, "preheatMinutes": 30, "surface": "STONE" },
      "steps": [
        { "text": "Mix the butter with garlic and herbs." },
        { "text": "Bake until golden.", "timerMinutes": 12 }
      ],
      "sortOrder": 1
    }
  ]
}
```

### DOUGH config (`dough_recipes.json`)

Extra fields per recipe:

| Field | Type | Default | Notes |
| --- | --- | --- | --- |
| `restMinutes` | int | 0 | Shown as REST time. Total `cookTimeMinutes = prepMinutes + restMinutes`. |
| `balls` | int | 3 | Number of dough balls. |
| `ballWeightG` | int | 480 | Weight of one ball in grams. |
| `oven` | object | omitted | Optional oven settings. |

Example:

```json
{
  "version": 1,
  "section": {
    "id": "dough",
    "titleKey": "section_dough",
    "sortOrder": 8,
    "showOnHome": false,
    "showOnRecipes": true
  },
  "recipes": [
    {
      "id": "preloaded_classic_dough",
      "name": "CLASSIC DOUGH",
      "description": "A reliable 62% hydration dough.",
      "imageRef": "placeholder://dough",
      "difficulty": "NORMAL",
      "prepMinutes": 20,
      "restMinutes": 120,
      "tips": "Let it come to room temperature before stretching.",
      "balls": 4,
      "ballWeightG": 250,
      "ingredients": [
        { "name": "Bread flour", "amount": 500, "unit": "GRAM" },
        { "name": "Water", "amount": 310, "unit": "MILLILITER" },
        { "name": "Salt", "amount": 12, "unit": "GRAM" },
        { "name": "Yeast", "amount": 2, "unit": "GRAM" }
      ],
      "steps": [
        { "text": "Mix flour, water, salt and yeast." },
        { "text": "Rest covered.", "timerMinutes": 120 }
      ],
      "sortOrder": 1
    }
  ]
}
```

### DESSERT, STARTER and SIDE_DISH configs (`dessert_recipes.json`, `starter_recipes.json`, `side_dish_recipes.json`)

These three files use the FOOD-style flat schema with the dish payload: `prepMinutes`, `cookMinutes`, `meal` (`DESSERT` / `STARTER` / `SIDE`), `servings`, `ingredients`, `steps`, optional `oven`, `tips`, `sortOrder` and `sectionIds`. The loader reads them with `parseDessert` / `parseStarter` / `parseSideDish` and builds a `DishRecipe` (servings, ingredients, steps, oven) on each recipe. Use `placeholder://dessert`, `placeholder://starter` or `placeholder://side_dish` when a recipe has no photo.

### INGREDIENT config (`ingredient_recipes.json`)

Extra fields per recipe:

| Field | Type | Default | Notes |
| --- | --- | --- | --- |
| `cookMinutes` | int | 0 | Shown as COOK time. Total `cookTimeMinutes = prepMinutes + cookMinutes`. |
| `amountG` | int | 450 | "MAKES" amount in grams. |
| `storage` | string | `""` | Storage card text. |

Example:

```json
{
  "version": 1,
  "section": {
    "id": "ingredients",
    "titleKey": "section_ingredients",
    "sortOrder": 9,
    "showOnHome": false,
    "showOnRecipes": true
  },
  "recipes": [
    {
      "id": "preloaded_quick_ricotta",
      "name": "QUICK RICOTTA",
      "description": "A simple homemade ricotta.",
      "imageRef": "placeholder://ingredient",
      "difficulty": "EASY",
      "prepMinutes": 10,
      "cookMinutes": 30,
      "tips": "Use within two days.",
      "amountG": 450,
      "ingredients": [
        { "name": "Whole milk", "amount": 1, "unit": "LITER" },
        { "name": "Lemon juice", "amount": 2, "unit": "TEASPOON" }
      ],
      "steps": [
        { "text": "Warm the milk, then stir in the lemon juice." },
        { "text": "Drain the curds." }
      ],
      "storage": "Fridge, covered, up to 2 days.",
      "sortOrder": 1
    }
  ]
}
```

## Section config

Each file has an optional `section` object:

| Field | Default (drinks / bakery / food / dough / ingredients / desserts / starters / side_dishes) | Notes |
| --- | --- | --- |
| `id` | `drinks` / `bakery` / `food` / `dough` / `ingredients` / `desserts` / `starters` / `side_dishes` | Section id. Recipes are added to this section automatically. Use an existing section id to add recipes to that section instead. |
| `titleKey` | `section_drinks` / `section_bakery` / `section_food` / `section_dough` / `section_ingredients` / `section_desserts` / `section_starters` / `section_side_dishes` | String resource name in `strings.xml`. If missing, the title is built from `id`. |
| `sortOrder` | 5 / 6 / 7 / 8 / 9 / 10 / 11 / 12 | Order of rows on the Recipes tab. |
| `showOnHome` | false | Show the row on Home. |
| `showOnRecipes` | true | Show the row on the Recipes tab. |

Pizza has no default section; use `sectionIds` on each pizza recipe.

A section is only added when its config has at least one valid recipe. Empty configs add nothing.

## Validation and sync

- Recipes with a blank `id` or `name` are skipped and logged.
- Duplicate ids (against `recipes_seed.json` or another config) are skipped and logged.
- Pizza recipes missing `dough` or `pizza` are skipped and logged.
- Drink recipes missing `drink` are skipped and logged.
- Bakery recipes missing `bakery` are skipped and logged.
- Ingredients with a blank name and steps with blank text are dropped from FOOD/DOUGH/INGREDIENT configs.
- A malformed config file is logged and skipped; the rest of the app still loads.
- The combined seed fingerprint is a hash of `recipes_seed.json` and the nine config files. Editing any of them triggers a preloaded sync on the next app launch after installing the new build. You do not need to bump `version` manually; it is kept for clarity.
- Preloaded recipes are replaced/removed according to the configs. User-created recipes are never touched.

## Build

```bash
./gradlew :app:assembleRelease
```

All nine JSON files are under `app/src/main/assets/preloaded/`, so they are packaged into the APK and available offline.
