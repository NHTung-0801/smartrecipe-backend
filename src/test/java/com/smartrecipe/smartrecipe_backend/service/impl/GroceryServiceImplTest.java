package com.smartrecipe.smartrecipe_backend.service.impl;

import com.smartrecipe.smartrecipe_backend.entity.*;import com.smartrecipe.smartrecipe_backend.enums.GroceryListStatus;
import com.smartrecipe.smartrecipe_backend.entity.User;
import com.smartrecipe.smartrecipe_backend.repository.GroceryItemRepository;
import com.smartrecipe.smartrecipe_backend.repository.GroceryListRecipeRepository;
import com.smartrecipe.smartrecipe_backend.repository.GroceryListRepository;
import com.smartrecipe.smartrecipe_backend.repository.IngredientRepository;
import com.smartrecipe.smartrecipe_backend.repository.RecipeRepository;
import com.smartrecipe.smartrecipe_backend.repository.RecipeIngredientRepository;
import com.smartrecipe.smartrecipe_backend.repository.PantryRepository;
import com.smartrecipe.smartrecipe_backend.repository.UserRepository;
import com.smartrecipe.smartrecipe_backend.service.PantryService;
import com.smartrecipe.smartrecipe_backend.service.UnitNormalizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GroceryServiceImplTest {

    @Mock private GroceryListRepository groceryListRepository;
    @Mock private GroceryItemRepository groceryItemRepository;
    @Mock private GroceryListRecipeRepository listRecipeRepository;
    @Mock private IngredientRepository ingredientRepository;
    @Mock private RecipeRepository recipeRepository;
    @Mock private RecipeIngredientRepository recipeIngredientRepository;
    @Mock private PantryRepository pantryRepository;
    @Mock private UnitNormalizationService unitNormalizationService;
    @Mock private PantryService pantryService;
    @Mock private UserRepository userRepository;

    private GroceryServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new GroceryServiceImpl(
                groceryListRepository,
                groceryItemRepository,
                listRecipeRepository,
                ingredientRepository,
                recipeRepository,
                recipeIngredientRepository,
                pantryRepository,
                unitNormalizationService,
                pantryService,
                userRepository
        );
        user = User.builder().id(7L).username("testuser").build();
    }

    @Test
    void generateFromRecipeScalesIngredientsToRequestedServings() {
        Ingredient beef = Ingredient.builder().id(3L).name("Thịt bò").baseUnit("g").build();
        Recipe recipe = Recipe.builder().id(20L).title("Bò xào").baseServings(2)
                .status(com.smartrecipe.smartrecipe_backend.enums.RecipeStatus.PUBLIC)
                .build();
        RecipeIngredient recipeIngredient = RecipeIngredient.builder().ingredient(beef)
                .amount(new BigDecimal("200")).unit("g").recipe(recipe).build();
        recipe.setIngredients(List.of(recipeIngredient));
        GroceryList list = GroceryList.builder().id(10L).user(user)
                .status(GroceryListStatus.ACTIVE).build();

        when(recipeRepository.findById(20L)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(20L)).thenReturn(List.of(recipeIngredient));
        when(groceryListRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(7L, GroceryListStatus.ACTIVE))
                .thenReturn(Optional.of(list));
        when(listRecipeRepository.findByGroceryListId(10L)).thenReturn(List.of());
        when(unitNormalizationService.toBaseUnit(new BigDecimal("200"), "g", beef))
                .thenReturn(new BigDecimal("200"));
        when(pantryRepository.findByUserIdAndIngredientIdOrderByExpiryDateAsc(7L, 3L))
                .thenReturn(List.of());
        when(groceryItemRepository.findFirstByGroceryListIdAndIngredientIdAndIsManual(10L, 3L, false))
                .thenReturn(Optional.empty());
        when(groceryItemRepository.findByGroceryListIdOrderByIngredient_Aisle_NameAsc(10L))
                .thenReturn(List.of());

        service.generateFromRecipe(7L, 20L, 4);

        ArgumentCaptor<GroceryItem> captor = ArgumentCaptor.forClass(GroceryItem.class);
        verify(groceryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getTotalNeeded()).isEqualByComparingTo("400");
        assertThat(captor.getValue().getFinalToBuy()).isEqualByComparingTo("400");
    }

    @Test
    void generateFromRecipeUsesBaseServingsWhenServingsParamIsNull() {
        Ingredient beef = Ingredient.builder().id(3L).name("Thịt bò").baseUnit("g").build();
        Recipe recipe = Recipe.builder().id(20L).title("Bò xào").baseServings(4)
                .status(com.smartrecipe.smartrecipe_backend.enums.RecipeStatus.PUBLIC)
                .build();
        RecipeIngredient recipeIngredient = RecipeIngredient.builder().ingredient(beef)
                .amount(new BigDecimal("400")).unit("g").recipe(recipe).build();
        recipe.setIngredients(List.of(recipeIngredient));
        GroceryList list = GroceryList.builder().id(10L).user(user)
                .status(GroceryListStatus.ACTIVE).build();

        when(recipeRepository.findById(20L)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(20L)).thenReturn(List.of(recipeIngredient));
        when(groceryListRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(7L, GroceryListStatus.ACTIVE))
                .thenReturn(Optional.of(list));
        when(listRecipeRepository.findByGroceryListId(10L)).thenReturn(List.of());
        when(unitNormalizationService.toBaseUnit(new BigDecimal("400"), "g", beef))
                .thenReturn(new BigDecimal("400"));
        when(pantryRepository.findByUserIdAndIngredientIdOrderByExpiryDateAsc(7L, 3L))
                .thenReturn(List.of());
        when(groceryItemRepository.findFirstByGroceryListIdAndIngredientIdAndIsManual(10L, 3L, false))
                .thenReturn(Optional.empty());
        when(groceryItemRepository.findByGroceryListIdOrderByIngredient_Aisle_NameAsc(10L))
                .thenReturn(List.of());

        service.generateFromRecipe(7L, 20L, null);

        ArgumentCaptor<GroceryItem> captor = ArgumentCaptor.forClass(GroceryItem.class);
        verify(groceryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getTotalNeeded()).isEqualByComparingTo("400");
        assertThat(captor.getValue().getFinalToBuy()).isEqualByComparingTo("400");
    }
    @Test
    void generateFromRecipeDoesNotDeductExpiredPantryLots() {
        Ingredient beef = Ingredient.builder().id(3L).name("Thịt bò").baseUnit("g").build();
        Recipe recipe = Recipe.builder().id(20L).title("Bò xào").baseServings(2)
                .status(com.smartrecipe.smartrecipe_backend.enums.RecipeStatus.PUBLIC)
                .build();
        RecipeIngredient recipeIngredient = RecipeIngredient.builder().ingredient(beef)
                .amount(new BigDecimal("200")).unit("g").recipe(recipe).build();
        recipe.setIngredients(List.of(recipeIngredient));
        GroceryList list = GroceryList.builder().id(10L).user(user)
                .status(GroceryListStatus.ACTIVE).build();
        // 150 g đã hết hạn hôm qua + 50 g còn hạn: chỉ 50 g được phép trừ vào danh sách cần mua
        UserPantry expiredLot = UserPantry.builder().user(user).ingredient(beef)
                .quantityAvailable(new BigDecimal("150"))
                .expiryDate(java.time.LocalDate.now().minusDays(1)).build();
        UserPantry freshLot = UserPantry.builder().user(user).ingredient(beef)
                .quantityAvailable(new BigDecimal("50"))
                .expiryDate(java.time.LocalDate.now().plusDays(5)).build();

        when(recipeRepository.findById(20L)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(20L)).thenReturn(List.of(recipeIngredient));
        when(groceryListRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(7L, GroceryListStatus.ACTIVE))
                .thenReturn(Optional.of(list));
        when(listRecipeRepository.findByGroceryListId(10L)).thenReturn(List.of());
        when(unitNormalizationService.toBaseUnit(new BigDecimal("200"), "g", beef))
                .thenReturn(new BigDecimal("200"));
        when(pantryRepository.findByUserIdAndIngredientIdOrderByExpiryDateAsc(7L, 3L))
                .thenReturn(List.of(expiredLot, freshLot));
        when(groceryItemRepository.findFirstByGroceryListIdAndIngredientIdAndIsManual(10L, 3L, false))
                .thenReturn(Optional.empty());
        when(groceryItemRepository.findByGroceryListIdOrderByIngredient_Aisle_NameAsc(10L))
                .thenReturn(List.of());

        service.generateFromRecipe(7L, 20L, 2);

        ArgumentCaptor<GroceryItem> captor = ArgumentCaptor.forClass(GroceryItem.class);
        verify(groceryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getPantryDeducted()).isEqualByComparingTo("50");
        assertThat(captor.getValue().getFinalToBuy()).isEqualByComparingTo("150");
    }

    @Test
    void generateFromRecipeSkipsUnconvertibleIngredientsInsteadOfFailing() {
        Ingredient beef = Ingredient.builder().id(3L).name("Thịt bò").baseUnit("g").build();
        Ingredient herb = Ingredient.builder().id(8L).name("Hành lá").baseUnit("g").build();
        Recipe recipe = Recipe.builder().id(20L).title("Bò xào").baseServings(2)
                .status(com.smartrecipe.smartrecipe_backend.enums.RecipeStatus.PUBLIC)
                .build();
        RecipeIngredient beefRi = RecipeIngredient.builder().ingredient(beef)
                .amount(new BigDecimal("200")).unit("g").recipe(recipe).build();
        RecipeIngredient herbRi = RecipeIngredient.builder().ingredient(herb)
                .amount(new BigDecimal("2")).unit("nhánh").recipe(recipe).build();
        recipe.setIngredients(List.of(beefRi, herbRi));
        GroceryList list = GroceryList.builder().id(10L).user(user)
                .status(GroceryListStatus.ACTIVE).build();

        when(recipeRepository.findById(20L)).thenReturn(Optional.of(recipe));
        when(recipeIngredientRepository.findByRecipeId(20L)).thenReturn(List.of(beefRi, herbRi));
        when(groceryListRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(7L, GroceryListStatus.ACTIVE))
                .thenReturn(Optional.of(list));
        when(listRecipeRepository.findByGroceryListId(10L)).thenReturn(List.of());
        when(unitNormalizationService.toBaseUnit(new BigDecimal("200"), "g", beef))
                .thenReturn(new BigDecimal("200"));
        when(unitNormalizationService.toBaseUnit(new BigDecimal("2"), "nhánh", herb))
                .thenThrow(new com.smartrecipe.smartrecipe_backend.exception.BadRequestException(
                        "Không thể quy đổi đơn vị 'nhánh' sang 'g' cho nguyên liệu Hành lá"));
        when(pantryRepository.findByUserIdAndIngredientIdOrderByExpiryDateAsc(7L, 3L))
                .thenReturn(List.of());
        when(groceryItemRepository.findFirstByGroceryListIdAndIngredientIdAndIsManual(10L, 3L, false))
                .thenReturn(Optional.empty());
        when(groceryItemRepository.findByGroceryListIdOrderByIngredient_Aisle_NameAsc(10L))
                .thenReturn(List.of());

        var response = service.generateFromRecipe(7L, 20L, 2);

        ArgumentCaptor<GroceryItem> captor = ArgumentCaptor.forClass(GroceryItem.class);
        verify(groceryItemRepository).save(captor.capture());
        assertThat(captor.getValue().getIngredient().getId()).isEqualTo(3L);
        assertThat(captor.getValue().getFinalToBuy()).isEqualByComparingTo("200");
        assertThat(response.getSkippedIngredients()).containsExactly("Hành lá (2 nhánh)");
    }

    @Test
    void getActiveListThrowsWhenNoneExists() {
        when(groceryListRepository.findFirstByUserIdAndStatusOrderByCreatedAtDesc(7L, GroceryListStatus.ACTIVE))
                .thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.getActiveList(7L))
                .isInstanceOf(com.smartrecipe.smartrecipe_backend.exception.ResourceNotFoundException.class);
    }

    @Test
    void getMyListsReturnsLists() {
        GroceryList activeList = GroceryList.builder().id(10L).user(user).status(GroceryListStatus.ACTIVE).build();
        when(groceryListRepository.findByUserIdOrderByCreatedAtDesc(7L)).thenReturn(List.of(activeList));

        var lists = service.getMyLists(7L);
        assertThat(lists).hasSize(1);
    }

    @Test
    void updateListUpdatesName() {
        GroceryList activeList = GroceryList.builder().id(10L).user(user).status(GroceryListStatus.ACTIVE).name("Old").build();
        when(groceryListRepository.findByIdAndUserId(10L, 7L)).thenReturn(Optional.of(activeList));
        when(groceryListRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        com.smartrecipe.smartrecipe_backend.dto.request.GroceryListRequest request = new com.smartrecipe.smartrecipe_backend.dto.request.GroceryListRequest();
        request.setName("New");

        var response = service.updateList(7L, 10L, request);
        assertThat(response.getName()).isEqualTo("New");
    }

    @Test
    void clearItemsDeletesItems() {
        GroceryList activeList = GroceryList.builder().id(10L).user(user).status(GroceryListStatus.ACTIVE).build();
        when(groceryListRepository.findByIdAndUserId(10L, 7L)).thenReturn(Optional.of(activeList));

        service.clearItems(7L, 10L);

        verify(groceryItemRepository).deleteByGroceryListId(10L);
    }
}
