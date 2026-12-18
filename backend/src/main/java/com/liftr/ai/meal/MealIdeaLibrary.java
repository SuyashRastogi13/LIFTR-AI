package com.liftr.ai.meal;

import com.liftr.ai.meal.MealIdeaDtos.MealIdea;
import com.liftr.nutrition.MealType;
import com.liftr.user.DietaryPreference;

import java.util.List;

import static com.liftr.nutrition.MealType.*;

/**
 * Built-in meal ideas, used when the AI isn't available. Values are rough
 * estimates for the portions listed, like the rest of the food data.
 */
final class MealIdeaLibrary {

    private MealIdeaLibrary() {
    }

    /** What a dish contains, from most to least restrictive. */
    enum Diet {
        VEGAN, VEGETARIAN, EGG, FISH, MEAT;

        boolean allowedFor(DietaryPreference p) {
            return switch (p) {
                case VEGAN -> this == VEGAN;
                case VEGETARIAN -> this == VEGAN || this == VEGETARIAN;
                case EGGETARIAN -> this == VEGAN || this == VEGETARIAN || this == EGG;
                case PESCATARIAN -> this != MEAT;
                case NONE -> true;
            };
        }
    }

    record Entry(MealType type, Diet diet, MealIdea idea) {
    }

    private static Entry e(MealType t, Diet d, String name, String desc, List<String> ingredients,
                           int kcal, int p, int c, int f) {
        return new Entry(t, d, new MealIdea(name, desc, ingredients, kcal, p, c, f));
    }

    static final List<Entry> IDEAS = List.of(
            // Breakfast
            e(BREAKFAST, Diet.VEGAN, "Peanut butter oats", "Slow carbs and a little protein to start the day.",
                    List.of("50 g rolled oats", "250 ml soy milk", "1 tbsp peanut butter", "1 banana"), 480, 18, 68, 15),
            e(BREAKFAST, Diet.VEGAN, "Besan chilla with chutney", "Gram flour pancakes, high in protein for a vegan breakfast.",
                    List.of("60 g besan", "onion, tomato, coriander", "1 tsp oil", "2 tbsp mint chutney"), 330, 15, 40, 11),
            e(BREAKFAST, Diet.VEGETARIAN, "Paneer bhurji with 2 rotis", "Scrambled paneer gives plenty of protein.",
                    List.of("100 g paneer", "onion, tomato, spices", "2 wheat rotis", "1 tsp oil"), 560, 28, 48, 27),
            e(BREAKFAST, Diet.VEGETARIAN, "Greek yogurt bowl", "Quick, high-protein and no cooking.",
                    List.of("200 g Greek yogurt", "30 g muesli", "1 tbsp honey", "handful of berries"), 380, 22, 52, 9),
            e(BREAKFAST, Diet.EGG, "Masala omelette with toast", "Eggs and whole-grain toast, ready in 10 minutes.",
                    List.of("3 eggs", "onion, tomato, chilli", "2 slices whole-wheat bread", "1 tsp oil"), 430, 24, 30, 22),
            e(BREAKFAST, Diet.EGG, "Boiled eggs and poha", "A light poha with eggs on the side for protein.",
                    List.of("60 g poha", "peas, peanuts, onion", "2 boiled eggs"), 420, 18, 52, 15),
            // Lunch
            e(LUNCH, Diet.VEGAN, "Rajma chawal", "Kidney beans and rice make a complete protein.",
                    List.of("1 cup rajma curry", "1 cup cooked rice", "salad"), 560, 20, 92, 11),
            e(LUNCH, Diet.VEGAN, "Chana masala with roti", "Chickpeas are filling and fibre-rich.",
                    List.of("1 cup chana masala", "2 wheat rotis", "cucumber salad"), 540, 20, 80, 14),
            e(LUNCH, Diet.VEGETARIAN, "Dal, paneer sabzi, rice and curd", "A balanced thali with protein from three sources.",
                    List.of("1 cup dal", "75 g paneer sabzi", "1 cup rice", "100 g curd"), 720, 34, 90, 24),
            e(LUNCH, Diet.VEGETARIAN, "Paneer tikka wrap", "Grilled paneer in a whole-wheat wrap.",
                    List.of("100 g paneer tikka", "1 whole-wheat wrap", "onion, capsicum", "mint yogurt"), 590, 30, 50, 29),
            e(LUNCH, Diet.EGG, "Egg curry with rice", "Two eggs in a tomato gravy with rice.",
                    List.of("2 eggs", "tomato onion gravy", "1 cup cooked rice"), 580, 22, 72, 21),
            e(LUNCH, Diet.FISH, "Fish curry and rice", "Lean fish with a light curry.",
                    List.of("150 g fish", "coconut-tomato curry", "1 cup cooked rice"), 610, 36, 70, 19),
            e(LUNCH, Diet.MEAT, "Chicken rice bowl", "Grilled chicken, rice and vegetables.",
                    List.of("150 g chicken breast", "1 cup cooked rice", "mixed vegetables", "1 tsp oil"), 620, 48, 70, 14),
            // Dinner
            e(DINNER, Diet.VEGAN, "Tofu stir-fry with rice", "Tofu and vegetables in a light soy sauce.",
                    List.of("150 g firm tofu", "mixed vegetables", "1 cup cooked rice", "1 tsp oil"), 520, 28, 62, 17),
            e(DINNER, Diet.VEGAN, "Moong dal khichdi", "Easy to digest and good for a late dinner.",
                    List.of("50 g moong dal", "50 g rice", "vegetables", "1 tsp oil"), 430, 17, 72, 8),
            e(DINNER, Diet.VEGETARIAN, "Palak paneer with roti", "Spinach and paneer with two rotis.",
                    List.of("1 cup palak paneer", "2 wheat rotis"), 540, 25, 45, 28),
            e(DINNER, Diet.VEGETARIAN, "Soya chunk pulao with raita", "Soya chunks add a lot of protein to a pulao.",
                    List.of("40 g soya chunks", "1 cup rice", "vegetables", "100 g raita"), 560, 33, 80, 11),
            e(DINNER, Diet.EGG, "Egg bhurji with roti", "Quick and high in protein.",
                    List.of("3 eggs", "onion, tomato", "2 wheat rotis", "1 tsp oil"), 500, 25, 42, 24),
            e(DINNER, Diet.FISH, "Grilled fish with vegetables", "A light, high-protein dinner.",
                    List.of("180 g fish fillet", "sautéed vegetables", "1 small potato"), 430, 40, 30, 15),
            e(DINNER, Diet.MEAT, "Chicken curry with roti", "Home-style curry with two rotis.",
                    List.of("150 g chicken", "onion-tomato curry", "2 wheat rotis"), 600, 42, 48, 24),
            // Snacks
            e(SNACK, Diet.VEGAN, "Roasted chana", "Crunchy, high in protein and fibre.",
                    List.of("40 g roasted chana"), 150, 8, 24, 2),
            e(SNACK, Diet.VEGAN, "Fruit and peanuts", "Natural sugar plus healthy fats.",
                    List.of("1 apple", "20 g peanuts"), 210, 6, 28, 10),
            e(SNACK, Diet.VEGETARIAN, "Sprouts chaat with curd", "Fresh and filling.",
                    List.of("1 cup moong sprouts", "onion, tomato, lemon", "100 g curd"), 230, 14, 30, 5),
            e(SNACK, Diet.VEGETARIAN, "Milk and banana", "An easy pre- or post-workout snack.",
                    List.of("250 ml milk", "1 banana"), 260, 9, 40, 8),
            e(SNACK, Diet.EGG, "Two boiled eggs", "Simple protein with almost no carbs.",
                    List.of("2 eggs", "salt and pepper"), 155, 13, 1, 11),
            e(SNACK, Diet.MEAT, "Chicken sandwich", "Lean chicken in whole-wheat bread.",
                    List.of("80 g chicken breast", "2 slices whole-wheat bread", "lettuce"), 300, 28, 28, 7)
    );
}
