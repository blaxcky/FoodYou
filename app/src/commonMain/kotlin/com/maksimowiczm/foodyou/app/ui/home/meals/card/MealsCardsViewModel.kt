package com.maksimowiczm.foodyou.app.ui.home.meals.card

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.maksimowiczm.foodyou.app.widget.updateCalorieWidgetValues
import com.maksimowiczm.foodyou.common.domain.database.TransactionProvider
import com.maksimowiczm.foodyou.common.domain.date.DateProvider
import com.maksimowiczm.foodyou.common.domain.event.EventBus
import com.maksimowiczm.foodyou.common.domain.food.NutrientValue.Companion.toNutrientValue
import com.maksimowiczm.foodyou.common.domain.food.NutritionFacts
import com.maksimowiczm.foodyou.common.domain.measurement.Measurement
import com.maksimowiczm.foodyou.common.domain.measurement.MeasurementType
import com.maksimowiczm.foodyou.common.domain.measurement.from
import com.maksimowiczm.foodyou.common.domain.measurement.rawValue
import com.maksimowiczm.foodyou.common.domain.measurement.type
import com.maksimowiczm.foodyou.common.domain.userpreferences.UserPreferencesRepository
import com.maksimowiczm.foodyou.common.extension.now
import com.maksimowiczm.foodyou.common.result.onError
import com.maksimowiczm.foodyou.common.result.onSuccess
import com.maksimowiczm.foodyou.food.domain.entity.FoodId
import com.maksimowiczm.foodyou.food.domain.entity.Product
import com.maksimowiczm.foodyou.food.domain.repository.ProductRepository
import com.maksimowiczm.foodyou.food.domain.usecase.ObserveMeasurementSuggestionsUseCase
import com.maksimowiczm.foodyou.fooddiary.domain.entity.CollapsedMealCard
import com.maksimowiczm.foodyou.fooddiary.domain.entity.DiaryEntry
import com.maksimowiczm.foodyou.fooddiary.domain.entity.DiaryFoodProduct
import com.maksimowiczm.foodyou.fooddiary.domain.entity.DiaryFoodRecipe
import com.maksimowiczm.foodyou.fooddiary.domain.entity.DiaryMeal
import com.maksimowiczm.foodyou.fooddiary.domain.entity.EatingOutPortion
import com.maksimowiczm.foodyou.fooddiary.domain.entity.FoodDiaryEntry
import com.maksimowiczm.foodyou.fooddiary.domain.entity.ManualDiaryEntry
import com.maksimowiczm.foodyou.fooddiary.domain.entity.MealCardMacro
import com.maksimowiczm.foodyou.fooddiary.domain.entity.MealsPreferences
import com.maksimowiczm.foodyou.fooddiary.domain.event.FoodDiaryEntryCreatedEvent
import com.maksimowiczm.foodyou.fooddiary.domain.repository.FoodDiaryEntryRepository
import com.maksimowiczm.foodyou.fooddiary.domain.repository.MealRepository
import com.maksimowiczm.foodyou.fooddiary.domain.repository.ManualDiaryEntryRepository
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.CreateFoodDiaryEntryUseCase
import com.maksimowiczm.foodyou.fooddiary.domain.usecase.ObserveDiaryMealsUseCase
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate

internal class MealsCardsViewModel(
    private val observeDiaryMealsUseCase: ObserveDiaryMealsUseCase,
    private val foodEntryRepository: FoodDiaryEntryRepository,
    private val manualEntryRepository: ManualDiaryEntryRepository,
    private val mealRepository: MealRepository,
    private val transactionProvider: TransactionProvider,
    private val dateProvider: DateProvider,
    private val productRepository: ProductRepository,
    private val observeMeasurementSuggestionsUseCase: ObserveMeasurementSuggestionsUseCase,
    private val createFoodDiaryEntryUseCase: CreateFoodDiaryEntryUseCase,
    private val eventBus: EventBus,
    private val mealsPreferencesRepository: UserPreferencesRepository<MealsPreferences>,
) : ViewModel() {
    private val dateState = MutableStateFlow<LocalDate?>(null)
    private val _selectedEntries = MutableStateFlow<Set<MealEntrySelectionKey>>(emptySet())
    val selectedEntries: StateFlow<Set<MealEntrySelectionKey>> = _selectedEntries

    val collapsedMealIds: StateFlow<Set<Long>> =
        dateState
            .flatMapLatest { date ->
                if (date == null) {
                    flowOf(emptySet())
                } else {
                    mealsPreferencesRepository.observe().map { preferences ->
                        preferences.collapsedMealCards
                            .asSequence()
                            .filter { it.date == date }
                            .map { it.mealId }
                            .toSet()
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(2_000),
                initialValue = emptySet(),
            )

    val diaryMeals: StateFlow<List<MealModel>?> =
        dateState
            .filterNotNull()
            .flatMapLatest { date -> observeDiaryMealsUseCase.observe(date) }
            .map { list -> list.map { it.toMealModel(productRepository) } }
            .map { meals ->
                val visibleKeys = meals.flatMap { meal -> meal.foods }.map { it.selectionKey }.toSet()
                _selectedEntries.value = _selectedEntries.value.intersect(visibleKeys)
                meals
            }
            .distinctUntilChanged()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(60_000),
                initialValue = null,
            )

    private val _layout = mealsPreferencesRepository.observe().map { it.layout }
    val layout =
        _layout.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _layout.first() },
        )

    private val _displayedMacros =
        mealsPreferencesRepository.observe().map { it.displayedMacros }
    val displayedMacros =
        _displayedMacros.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _displayedMacros.first() },
        )

    private val _showMacrosInFoodEntries =
        mealsPreferencesRepository.observe().map { it.showMacrosInFoodEntries }
    val showMacrosInFoodEntries =
        _showMacrosInFoodEntries.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _showMacrosInFoodEntries.first() },
        )

    private val _macroStyle = mealsPreferencesRepository.observe().map { it.macroStyle }
    val macroStyle =
        _macroStyle.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _macroStyle.first() },
        )

    private val _showMealTimes = mealsPreferencesRepository.observe().map { it.showMealTimes }
    val showMealTimes =
        _showMealTimes.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _showMealTimes.first() },
        )

    private val _eatingOutKcal = mealsPreferencesRepository.observe().map { it.eatingOutKcal }
    val eatingOutKcal =
        _eatingOutKcal.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(2_000),
            initialValue = runBlocking { _eatingOutKcal.first() },
        )

    val quickCaptureProducts: StateFlow<List<QuickCaptureProductModel>> =
        productRepository
            .observeQuickCaptureProducts()
            .flatMapLatest { products ->
                if (products.isEmpty()) {
                    flowOf(emptyList())
                } else {
                    combine(
                        products.map { product ->
                            observeMeasurementSuggestionsUseCase
                                .observeLatestOrDefault(product.id)
                                .map { product.toQuickCaptureProductModel(it) }
                        }
                    ) {
                        it.toList()
                    }
                }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(2_000),
                initialValue = emptyList(),
            )

    private val _quickCaptureState = MutableStateFlow(QuickCaptureState())
    val quickCaptureState: StateFlow<QuickCaptureState> = _quickCaptureState

    /** Runs the sheet's writes one after another, so quick taps cannot log an entry twice. */
    private val quickCaptureMutex = Mutex()

    fun setDate(date: LocalDate) {
        viewModelScope.launch {
            if (dateState.value != date) {
                clearSelection()
            }
            dateState.value = date
        }
    }

    fun enterSelection(model: MealEntryModel) {
        _selectedEntries.value = setOf(model.selectionKey)
    }

    fun toggleSelection(model: MealEntryModel) {
        val key = model.selectionKey
        _selectedEntries.value =
            if (key in _selectedEntries.value) {
                _selectedEntries.value - key
            } else {
                _selectedEntries.value + key
            }
    }

    fun clearSelection() {
        _selectedEntries.value = emptySet()
    }

    fun toggleMealCollapsed(mealId: Long) {
        val date = dateState.value ?: return
        val card = CollapsedMealCard(date = date, mealId = mealId)
        viewModelScope.launch {
            mealsPreferencesRepository.update {
                copy(
                    collapsedMealCards =
                        if (card in collapsedMealCards) {
                            collapsedMealCards - card
                        } else {
                            collapsedMealCards + card
                        }
                )
            }
        }
    }

    fun deleteSelectedEntries() {
        val selected = _selectedEntries.value
        if (selected.isEmpty()) return

        viewModelScope.launch {
            transactionProvider.withTransaction {
                selected.forEach { key ->
                    when (key) {
                        is MealEntrySelectionKey.Food -> foodEntryRepository.delete(key.id)
                        is MealEntrySelectionKey.Manual -> manualEntryRepository.delete(key.id)
                    }
                }
            }
            updateCalorieWidgetValues()
            clearSelection()
        }
    }

    fun moveSelectedEntries(targetMealId: Long) {
        val selected = _selectedEntries.value
        if (selected.isEmpty()) return

        viewModelScope.launch {
            val targetMeal = mealRepository.observeMeal(targetMealId).firstOrNull() ?: return@launch
            val now = dateProvider.now()
            transactionProvider.withTransaction {
                selected.forEach { key ->
                    when (key) {
                        is MealEntrySelectionKey.Food -> {
                            val entry = foodEntryRepository.observe(key.id).firstOrNull()
                            if (entry != null) {
                                foodEntryRepository.update(
                                    entry.copy(mealId = targetMeal.id, updatedAt = now)
                                )
                            }
                        }

                        is MealEntrySelectionKey.Manual -> {
                            val entry = manualEntryRepository.observe(key.id).firstOrNull()
                            if (entry != null) {
                                manualEntryRepository.update(
                                    entry.copy(mealId = targetMeal.id, updatedAt = now)
                                )
                            }
                        }
                    }
                }
            }
            clearSelection()
        }
    }

    fun onDeleteEntry(model: MealEntryModel) {
        viewModelScope.launch {
            when (model) {
                is FoodMealEntryModel -> foodEntryRepository.delete(model.id)
                is ManualMealEntryModel -> manualEntryRepository.delete(model.id)
            }
            updateCalorieWidgetValues()
        }
    }

    fun onAddToEntry(model: MealEntryModel, addition: EntryAddition) {
        viewModelScope.launch {
            val now = dateProvider.now()
            when (model) {
                is FoodMealEntryModel -> {
                    val entry = foodEntryRepository.observe(model.id).firstOrNull() ?: return@launch
                    val measurement = (addition as? EntryAddition.Food)?.measurement ?: return@launch
                    val updatedMeasurement =
                        entry.measurementWithAddition(measurement) ?: return@launch
                    foodEntryRepository.update(
                        entry.copy(measurement = updatedMeasurement, updatedAt = now)
                    )
                }

                is ManualMealEntryModel -> {
                    val entry =
                        manualEntryRepository.observe(model.id).firstOrNull() ?: return@launch
                    val amount = (addition as? EntryAddition.Manual)?.factor ?: return@launch
                    if (!amount.isFinite() || amount <= 0.0 || !(1.0 + amount).isFinite()) return@launch
                    manualEntryRepository.update(
                        entry.copy(
                            nutritionFacts = entry.nutritionFacts * (1.0 + amount),
                            updatedAt = now,
                        )
                    )
                }
            }
            updateCalorieWidgetValues()
        }
    }

    /** Sets the amount to log. An entry that is already logged follows the change. */
    fun setQuickCaptureAmount(product: QuickCaptureProductModel, measurement: Measurement) {
        _quickCaptureState.update { it.copy(amounts = it.amounts + (product.id to measurement)) }
        viewModelScope.launch {
            val updated =
                quickCaptureMutex.withLock {
                    val state = _quickCaptureState.value
                    val logged = state.loggedProducts[product.id] ?: return@withLock false
                    val entry =
                        foodEntryRepository.observe(logged.entryId).firstOrNull()
                            ?: return@withLock false
                    foodEntryRepository.update(
                        entry.copy(
                            measurement = state.amount(product),
                            updatedAt = dateProvider.now(),
                        )
                    )
                    true
                }
            if (updated) updateCalorieWidgetValues()
        }
    }

    /** Logs the product for the meal, or takes back the entry the open sheet logged before. */
    fun toggleQuickCaptureProduct(product: QuickCaptureProductModel, mealId: Long) {
        val date = dateState.value ?: return
        viewModelScope.launch {
            quickCaptureMutex.withLock {
                val logged = _quickCaptureState.value.loggedProducts[product.id]
                if (logged != null) {
                    foodEntryRepository.delete(logged.entryId)
                    _quickCaptureState.update {
                        it.copy(loggedProducts = it.loggedProducts - product.id)
                    }
                    return@withLock
                }

                val measurement = _quickCaptureState.value.amount(product)
                createFoodDiaryEntryUseCase
                    .createDiaryEntry(
                        measurement = measurement,
                        mealId = mealId,
                        date = date,
                        food = product.toDiaryProduct(),
                    )
                    .onSuccess { entryId ->
                        _quickCaptureState.update {
                            it.copy(
                                // Keeps the logged amount once it also becomes the suggestion.
                                amounts = mapOf(product.id to measurement) + it.amounts,
                                loggedProducts =
                                    it.loggedProducts +
                                        (product.id to
                                            QuickCaptureState.LoggedProduct(entryId, measurement)),
                            )
                        }
                        publishCreatedEvent(product.id, measurement)
                    }
                    .onError {
                        error("Failed to create quick-capture entry for product ${product.id}")
                    }
            }
            updateCalorieWidgetValues()
        }
    }

    /**
     * Logs an estimated meal as a manual entry, or takes it back. A meal has one portion, so another
     * one replaces the portion the open sheet logged before.
     *
     * Only the energy is known; the macros are stored as 0, like those of a quick add with nothing
     * but energy, so the entry can be edited the same way.
     */
    fun toggleEatingOutPortion(
        portion: EatingOutPortion,
        name: String,
        energyKcal: Double,
        mealId: Long,
    ) {
        val date = dateState.value ?: return
        viewModelScope.launch {
            quickCaptureMutex.withLock {
                val logged = _quickCaptureState.value.loggedPortion
                val loggedPortion =
                    transactionProvider.withTransaction {
                        logged?.let { manualEntryRepository.delete(it.entryId) }
                        if (logged?.portion == portion) return@withTransaction null
                        val entryId =
                            manualEntryRepository.insert(
                                name = name,
                                mealId = mealId,
                                date = date,
                                nutritionFacts =
                                    NutritionFacts(
                                        energy = energyKcal.toNutrientValue(),
                                        proteins = 0.0.toNutrientValue(),
                                        carbohydrates = 0.0.toNutrientValue(),
                                        fats = 0.0.toNutrientValue(),
                                    ),
                                createdAt = dateProvider.now(),
                            )
                        QuickCaptureState.LoggedPortion(portion, entryId)
                    }
                _quickCaptureState.update { it.copy(loggedPortion = loggedPortion) }
            }
            updateCalorieWidgetValues()
        }
    }

    /** Called when the sheet closes: its entries stay, and the next sheet starts afresh. */
    fun finishQuickCapture() {
        viewModelScope.launch {
            quickCaptureMutex.withLock {
                val state = _quickCaptureState.value
                state.loggedProducts.forEach { (productId, logged) ->
                    // Remember only the final amount, not every step on the way to it.
                    state.amounts[productId]
                        ?.takeIf { it != logged.suggested }
                        ?.let { publishCreatedEvent(productId, it) }
                }
                _quickCaptureState.value = QuickCaptureState()
            }
        }
    }

    private fun publishCreatedEvent(productId: FoodId.Product, measurement: Measurement) {
        eventBus.publish(
            FoodDiaryEntryCreatedEvent(
                foodId = productId,
                timestamp = dateProvider.nowInstant(),
                measurement = measurement,
            )
        )
    }
}

internal data class QuickCaptureProductModel(
    val id: FoodId.Product,
    val name: String,
    val brand: String?,
    val isLiquid: Boolean,
    val totalWeight: Double?,
    val servingWeight: Double?,
    val product: Product,
    /** The amount suggested for the next entry: the last one used, or a default. */
    val measurement: Measurement,
) {
    val headline: String = product.headline

    /** The energy of [measurement] in kcal, or null when the product does not tell it. */
    fun energyKcal(measurement: Measurement): Double? {
        val weight = product.weight(measurement) ?: return null
        return product.nutritionFacts.energy.value?.let { it * weight / 100 }
    }

    val possibleMeasurementTypes: List<MeasurementType> =
        buildList {
            if (isLiquid) {
                add(MeasurementType.Milliliter)
            } else {
                add(MeasurementType.Gram)
            }
            if (servingWeight != null) {
                add(MeasurementType.Serving)
            }
            if (totalWeight != null) {
                add(MeasurementType.Package)
            }
        }
}

private fun Product.toQuickCaptureProductModel(
    measurement: Measurement
): QuickCaptureProductModel =
    QuickCaptureProductModel(
        id = id,
        name = name,
        brand = brand,
        isLiquid = isLiquid,
        totalWeight = totalWeight,
        servingWeight = servingWeight,
        product = this,
        measurement = measurement,
    )

private fun QuickCaptureProductModel.toDiaryProduct(): DiaryFoodProduct =
    DiaryFoodProduct(
        id = id,
        name = headline,
        nutritionFacts = product.nutritionFacts,
        servingWeight = servingWeight,
        totalWeight = totalWeight,
        isLiquid = isLiquid,
        source = product.source,
        note = product.note,
    )

private suspend fun DiaryMeal.toMealModel(productRepository: ProductRepository): MealModel =
    MealModel(
        id = meal.id,
        name = meal.name,
        from = meal.from,
        to = meal.to,
        isAllDay = meal.from == meal.to,
        foods = entries.map { it.toMealEntryModel(productRepository) },
        energy = nutritionFacts.energy.value?.roundToInt() ?: 0,
        proteins = nutritionFacts.proteins.value ?: 0.0,
        carbohydrates = nutritionFacts.carbohydrates.value ?: 0.0,
        fats = nutritionFacts.fats.value ?: 0.0,
    )

private suspend fun DiaryEntry.toMealEntryModel(
    productRepository: ProductRepository
): MealEntryModel =
    when (this) {
        is FoodDiaryEntry -> {
            val product = (food as? DiaryFoodProduct)?.resolvedProduct(productRepository)
            FoodMealEntryModel(
                id = id,
                mealId = mealId,
                editableProductId = product?.id,
                portions = product?.portions.orEmpty(),
                name = food.name,
                energy = nutritionFacts.energy.value?.roundToInt(),
                proteins = nutritionFacts.proteins.value,
                carbohydrates = nutritionFacts.carbohydrates.value,
                fats = nutritionFacts.fats.value,
                measurement = measurement,
                weight = weight,
                isLiquid = food.isLiquid,
                isRecipe = food is DiaryFoodRecipe,
                totalWeight = food.totalWeight,
                servingWeight = food.servingWeight,
            )
        }

        is ManualDiaryEntry ->
            ManualMealEntryModel(
                id = id,
                mealId = mealId,
                name = name,
                energy = nutritionFacts.energy.value?.roundToInt(),
                proteins = nutritionFacts.proteins.value,
                carbohydrates = nutritionFacts.carbohydrates.value,
                fats = nutritionFacts.fats.value,
            )
    }

private suspend fun DiaryFoodProduct.resolvedProduct(
    productRepository: ProductRepository
): Product? {
    val sourceUrl = source.url?.takeIf { it.isNotBlank() } ?: return null
    return productRepository.getProductBySource(source.type, sourceUrl)
}

internal fun FoodDiaryEntry.measurementWithAddition(addition: Measurement): Measurement? {
    if (!addition.rawValue.isFinite() || addition.rawValue <= 0.0) return null
    val amount =
        if (addition.type == measurement.type) addition.rawValue
        else {
            fun unitWeight(value: Measurement): Double? =
                when (value) {
                    is Measurement.Gram -> if (food.isLiquid) null else 1.0
                    is Measurement.Ounce -> if (food.isLiquid) null else Measurement.Ounce(1.0).metric
                    is Measurement.Milliliter -> if (food.isLiquid) 1.0 else null
                    is Measurement.FluidOunce ->
                        if (food.isLiquid) Measurement.FluidOunce(1.0).metric else null
                    is Measurement.Serving -> food.servingWeight
                    is Measurement.Package -> food.totalWeight
                }?.takeIf { it.isFinite() && it > 0.0 }
            val sourceWeight = unitWeight(addition) ?: return null
            val targetWeight = unitWeight(measurement) ?: return null
            addition.rawValue * sourceWeight / targetWeight
        }
    val total = measurement.rawValue + amount
    if (!amount.isFinite() || amount <= 0.0 || !total.isFinite() || total <= 0.0) return null
    return Measurement.from(measurement.type, total)
}
