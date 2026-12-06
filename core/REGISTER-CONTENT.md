# Регистрация контента аннотациями

`@RegisterContent` автоматически регистрирует публичные классы, наследующие
`Item`, `Block`, `BlockEntity`, `Entity`, `AbstractContainerMenu`, и классы,
реализующие `ContentTab`. Также можно объявлять каталоги блоков, рецепты,
серверные команды, генераторы чанков, частицы и эффекты. Клиентские объявления
включают экраны, renderer, клавиши и sprite-провайдеры частиц.
Processor записывает common-классы в `META-INF/sdmal/content`, клиентские —
в отдельный `META-INF/sdmal/content-client`; библиотека обнаруживает
все индексы модов и подключает регистрацию к Fabric/Forge/NeoForge. Сгенерированные
Java-классы и ручной вызов регистрации не нужны.

## Предмет и блок

```java
import dev.sixik.sdmal.api.content.annotations.RegisterContent;
import net.minecraft.world.item.Item;

@RegisterContent(id = "mymod:token", tab = "mymod:main", ordinal = 0)
public final class TokenItem extends Item {
    public TokenItem(Properties properties) {
        super(properties.stacksTo(16));
    }
}
```

```java
import net.minecraft.world.level.block.Block;

@RegisterContent(id = "mymod:decorative_block", tab = "mymod:main", ordinal = 1)
public final class DecorativeBlock extends Block {
    public DecorativeBlock(Properties properties) {
        super(properties.strength(3.0f));
    }
}
```

Блок автоматически получает `BlockItem` с тем же id. Если нужен собственный
предмет блока, аннотируйте подкласс `BlockItem` с тем же id и публичным
конструктором `(Block, Item.Properties)`.

`id` должен быть namespaced и lowercase. Если `tab` пустой или не указан,
автоматического добавления предмета во вкладки нет. Если вкладка указана, но её
класс не объявлен, создаётся стандартная вкладка: название — перевод
`itemGroup.namespace.path`, иконка — первый предмет по порядку.

Порядок автоматических предметов во вкладке: сначала `ordinal` по возрастанию,
затем полный `id` при равном значении. Поддерживаются отрицательные значения.
Порядок исходников, загрузчиков и индексов модов на результат не влияет.

## BlockEntity и стандартный блок

```java
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

@RegisterContent(id = "mymod:machine", tab = "mymod:main", ordinal = 2)
public final class MachineEntity extends BlockEntity {
    public MachineEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }
}
```

Будут созданы три записи с id `mymod:machine`: блок, его `BlockItem` и
`BlockEntityType<MachineEntity>`. Тип передаётся в конструктор автоматически.
Стандартный блок — `RegisteredEntityBlock`: обычный модельный рендер, базовая
прочность 1.5, фабрика этой BlockEntity и отсутствие vanilla ticker.

Свою логику блока можно добавить отдельным классом с **тем же id**:

```java
import dev.sixik.sdmal.api.content.RegisteredEntityBlock;

@RegisterContent(id = "mymod:machine")
public final class MachineBlock extends RegisteredEntityBlock {
    public MachineBlock(Properties properties) {
        super(properties.strength(5.0f));
    }
}
```

Этот класс заменит стандартный блок, сохранив автоматические фабрику BlockEntity
и BlockItem. Повторных записей блока и предмета не будет.
Можно использовать другой подкласс `Block`, реализующий `EntityBlock`, и задать
собственную фабрику/тикер стандартными средствами Minecraft.
Обычный `Block` без `EntityBlock` при совпадающем id отклоняется.
`RegisteredEntityBlock` также требует аннотированную BlockEntity с тем же id;
отсутствующая пара обнаруживается при старте, до установки блока в мире.

Если у собственного блока `tab` не указан, используются `tab` и `ordinal` сущности.
Если оба класса явно указывают вкладку, их `tab` и `ordinal` должны совпадать.
Явно объявленный предмет с тем же id задаёт окончательные `tab`/`ordinal`, включая
пустой `tab`, позволяющий скрыть предмет из вкладок.

Для ECS вместо `BlockEntity` наследуйте `EcsBlockEntity` и реализуйте
`createComponents(EcsObject)`. Игровой пример `AnnotatedMachineEntity` именно
так подключает существующий компонент генератора. ECS продолжает тикать через мир;
регистрация не добавляет второй ticker. Обычные BlockEntity с vanilla-логикой
получают ticker только из собственного блока.

## Своя вкладка

`CreativeModeTab` создаётся разными API в 1.19 и новых Minecraft. Чтобы один класс
работал на всех версиях, аннотируйте реализацию `ContentTab`:

```java
import dev.sixik.sdmal.api.content.ContentTab;
import dev.sixik.sdmal.api.content.RegisteredContent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

@RegisterContent(id = "mymod:main")
public final class MainTab implements ContentTab {
    @Override
    public Component title() {
        return Component.literal("My machines");
    }

    @Override
    public ItemStack icon() {
        return RegisteredContent.item(TokenItem.class).getDefaultInstance();
    }
}
```

Необязательные методы:

- `title()` — заголовок; `null` оставляет стандартный перевод;
- `icon()` — иконка; `ItemStack.EMPTY` выбирает первый автоматический предмет,
  а для пустой вкладки — сундук;
- `appendItems(Consumer<ItemStack>)` — дополнительные предметы после упорядоченного
  автоматического содержимого; не добавляйте один и тот же стэк повторно.

Предметы с соответствующим `tab` попадут в эту вкладку автоматически. Не требуется
самостоятельно перечислять их в `appendItems`. Настройка названия/иконки и добавление
дополнительных элементов поддерживаются общим API; subclassing нативного
`CreativeModeTab` и произвольная настройка его версионного builder в этот контракт
не входят.

Можно ссылаться на существующую vanilla-вкладку: например,
`tab = "minecraft:building_blocks"`. Автоматические предметы добавляются в её конец
с сортировкой по `ordinal`/`id`; существующий контент не пересортировывается.
Идентификаторы остальных vanilla-вкладок зависят от версии: в 1.19.2 используются
`minecraft:decorations`, `minecraft:redstone`, `minecraft:transportation`,
`minecraft:misc`, `minecraft:food`, `minecraft:tools`, `minecraft:combat`,
`minecraft:brewing`, `minecraft:materials` и служебные `search`/`inventory`.
Для неизвестного id с namespace `minecraft` выдаётся ошибка вместо новой вкладки.

Новые модовые id вкладок из `tab` считаются принадлежащими автоматической
регистрации, если вкладка ещё не существует при обнаружении. Для модовой вкладки,
которую тоже регистрируете аннотацией, используйте тот же id. Не смешивайте такую
декларацию с отложенной ручной регистрацией того же id другим механизмом.

## Entity и её renderer

Это мировая `Entity`, отдельная категория от `BlockEntity`:

```java
@RegisterContent(id = "mymod:worker")
@EntitySettings(category = MobCategory.CREATURE, width = 0.6f, height = 1.8f,
        trackingRange = 8, updateInterval = 3)
public final class Worker extends PathfinderMob {
    public Worker(EntityType<? extends Worker> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes();
    }
}
```

Достаточно `@RegisterContent`; `@EntitySettings` необязательна. По умолчанию:
`MISC`, размеры `0.6 × 1.8` блока, tracking range `5` чанков, интервал `3` тика,
без fire immunity. Размеры должны быть конечными и положительными; tracking range
неотрицательный, интервал положительный. Для всех `LivingEntity` обязателен
`public static AttributeSupplier.Builder createAttributes()`; публичный метод
может наследоваться. Библиотека подключит атрибуты к событию Forge/NeoForge или
FabricDefaultAttributeRegistry. У обычных неживых Entity атрибуты не требуются.

`EntityType` получается через `RegisteredContent.entityType(Worker.class)`.
Конструктор `(EntityType, Level)` вызывается самим Minecraft при создании/загрузке
экземпляра, а не при обнаружении аннотации. Регистрация не создаёт spawn egg,
естественные spawn rules, AI или предмет во вкладке. Для яйца можно отдельно
аннотировать свой `SpawnEggItem` по обычному контракту `Item.Properties`.

Чтобы автоматизировать клиентскую сторону, аннотируйте свой renderer с **тем же id**:

```java
@RegisterContent(id = "mymod:worker")
public final class WorkerRenderer extends YourWorkerRendererBase {
    public WorkerRenderer(EntityRendererProvider.Context context) {
        super(context);
    }
}
```

Renderer должен наследоваться от `EntityRenderer<Worker>` либо совместимого
родительского типа; version-specific generic render state задаётся обычным
Minecraft API. Публичный конструктор получает `EntityRendererProvider.Context`.
Renderer регистрируется в клиентском lifecycle, а сам экземпляр создаётся только
когда Minecraft предоставляет контекст ресурсов. Модели, текстуры и собственные
model layers остаются частью renderer. Аннотированный renderer без common Entity
с таким id, повторный renderer и несовместимый generic-тип отклоняются.

Готовый пример: `AnnotatedWorldEntity` и `client/AnnotatedEntityRenderer`.
В игре: `/summon sdmal:annotated_entity` — стойка с обычным vanilla renderer.

## ContainerMenu и его Screen

Используйте одинаковый id у common-меню и клиентского экрана:

```java
@RegisterContent(id = "mymod:shop")
public final class ShopMenu extends AbstractContainerMenu {
    public ShopMenu(MenuType<?> type, int windowId, Inventory inventory) {
        super(type, windowId);
        // Создать слоты и data slots по обычным правилам Minecraft.
    }

    // stillValid и quickMoveStack реализуются по правилам вашего меню.
}
```

```java
@RegisterContent(id = "mymod:shop")
public final class ShopScreen extends AbstractContainerScreen<ShopMenu> {
    public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    // Отрисовка по клиентскому API выбранной версии Minecraft.
}
```

Оба класса регистрируются автоматически. `MenuType` создаётся на обеих сторонах;
клиентский экран подхватывается отдельно. Для меню поддерживается также
`(int windowId, Inventory inventory)`, если класс сам получает свой тип через
отложенный lookup. Конструктор экрана может принимать совместимый родительский
тип меню: это позволяет наследовать vanilla `ContainerScreen` для `ChestMenu`.
Проверяются фактические generic-аргументы, включая промежуточные базовые классы.
`tab` у Entity, меню, экранов и renderer запрещён: сами они не предметы.

Открытие выполняется сервером обычным `MenuProvider`, это игровое действие:

```java
player.openMenu(new SimpleMenuProvider(
        (windowId, inventory, openingPlayer) ->
                RegisteredContent.menu(ShopMenu.class, windowId, inventory),
        Component.literal("Shop")));
```

Вызывайте это на серверном потоке и проверяйте право игрока открыть магазин.
`RegisteredContent.menuType(ShopMenu.class)` возвращает нативный зарегистрированный
тип. Клиент создаст меню и соответствующий экран по пакету открытия Minecraft;
собственные вызовы `MenuScreens.register`, DeferredRegister меню и Fabric-регистрация
не нужны.

### Меню с данными открытия

На Minecraft 1.21.1 и новее `@MenuOpeningData` передаёт данные от сервера к
клиенту вместе с открытием меню. Укажите тип данных, добавьте его последним
аргументом конструктора и объявите публичную статическую фабрику кодека.

```java
@RegisterContent(id = "mymod:shop")
@MenuOpeningData(BlockPos.class)
public final class ShopMenu extends AbstractContainerMenu {
    private final BlockPos shopPos;

    public ShopMenu(MenuType<?> type, int windowId, Inventory inventory, BlockPos shopPos) {
        super(type, windowId);
        this.shopPos = shopPos;
    }

    public static StreamCodec<RegistryFriendlyByteBuf, BlockPos> openingDataCodec() {
        return BlockPos.STREAM_CODEC.cast();
    }

    // stillValid и quickMoveStack реализуются по правилам вашего меню.
}
```

На серверном потоке после проверки доступа к магазину:

```java
RegisteredContent.openMenu(player, ShopMenu.class, Component.literal("Shop"), shopPos);
```

Обе стороны получают `shopPos` в конструкторе. Клиентский экран по-прежнему
связывается с меню по id. Для обновлений уже открытого меню используйте slots,
data slots или сетевой API.

## Обычный Screen без меню

У standalone UI нет `MenuType` и серверной регистрации. Аннотация добавляет
клиентскую фабрику с `(Component title)` либо noarg-конструктором:

```java
@RegisterContent(id = "mymod:settings")
public final class SettingsScreen extends Screen {
    public SettingsScreen(Component title) {
        super(title);
    }
}

// Только из клиентского кода, например key binding или обработчика кнопки:
RegisteredScreens.open(SettingsScreen.class, Component.literal("Settings"));
```

`dev.sixik.sdmal.api.content.client.RegisteredScreens.open` ставит создание и показ
на клиентский поток. `create(Class, Component)` создаёт без показа и требует уже
находиться на клиентском потоке. Noarg-экран задаёт заголовок сам. Container screens
открываются с сервера через `MenuProvider` или `RegisteredContent.openMenu`.

## Каталог блоков

```java
@RegisterContent(id = "mymod:trim", tab = "mymod:main")
public final class TrimCatalog implements BlockCatalog {
    @Override
    public void describe(Entries blocks) {
        blocks.add("light_trim", 0, properties -> new Block(properties.strength(1.5F)));
        blocks.add("dark_trim", 1, properties -> new Block(properties.strength(1.5F)));
    }
}
```

Каждая запись получает блок и BlockItem в пространстве имён каталога. Для доступа
используйте `RegisteredContent.block("mymod:light_trim")` и
`RegisteredContent.item("mymod:light_trim")`. Порядок во вкладке задаёт ordinal
каждой записи. Переданные в фабрику свойства уже содержат ключ блока.

## Рецепты, команды и генераторы чанков

- `RecipeContent<R>` возвращает `RecipeSerializer<R>` из `serializer()`.
  Для рецепта с существующим типом переопределите `registersRecipeType()` и
  верните `false`. Используйте `RegisteredContent.recipeSerializer(Declaration.class)`
  и `RegisteredContent.recipeType(Declaration.class)` для созданных записей.
- `CommandContent.register(dispatcher, registries, environment)` добавляет
  команды при построении серверного диспетчера. Имена команд задаются их литералами.
- `ChunkGeneratorContent.codec()` возвращает `MapCodec` генератора. Его id
  используется в данных Minecraft при выборе типа генератора.

## Клавиши, частицы и эффекты

- Аннотированный `KeyMapping` с публичным конструктором без аргументов
  появляется в настройках управления. `RegisteredKeyMappings.get(MyKey.class)`
  возвращает зарегистрированный экземпляр на клиенте.
- `ParticleType` или `SimpleParticleType` объявляется в common-коде. Для
  `SimpleParticleType` клиентский `SpriteParticleProvider<T>` с тем же id
  получает `SpriteSet` в конструкторе. Текстуры объявляются обычным для
  Minecraft способом.
- Аннотированные `MobEffect` и `ParticleType` доступны через
  `RegisteredContent.mobEffect(MyEffect.class)` и
  `RegisteredContent.particleType(MyParticle.class)`.

## Разделение клиента и dedicated server

`META-INF/sdmal/content-client` никогда не читается common discovery. На dedicated
server не загружаются Screen, renderer и их классы Minecraft. Не ссылайтесь на
`RegisteredScreens`, экраны и renderer из common static initializers.
Имена клиентских классов в аннотацию меню/Entity передавать не нужно — пары
связываются по строковому id, без зависимости common-кода от client-класса.

Если мод компилирует клиентский код отдельным source set, подключите processor
также к этому source set и включите его `content-client` resource в итоговый JAR.
При объединении модулей сохраняйте строки **обоих** индексов. Common-меню/Entity
должны присутствовать на обеих физических сторонах, экраны/renderer — на клиенте.

## Конструкторы и доступ к экземплярам

| Тип | Публичный конструктор |
| --- | --- |
| `Item` | `(Item.Properties)` |
| `Block` | `(BlockBehaviour.Properties)` |
| `BlockItem` | `(Block, Item.Properties)` |
| `BlockEntity` | `(BlockEntityType<?>, BlockPos, BlockState)` |
| `BlockEntity`, альтернативно | `(BlockPos, BlockState)`; тип разрешается самим классом |
| `ContentTab` | без аргументов |
| `Entity` | `(EntityType<?>, Level)` |
| `LivingEntity` | тот же конструктор + `public static AttributeSupplier.Builder createAttributes()` |
| `AbstractContainerMenu` | `(MenuType<?>, int, Inventory)` либо `(int, Inventory)` |
| `AbstractContainerScreen<M>` | `(M, Inventory, Component)`, допустим совместимый menu superclass |
| `EntityRenderer` | `(EntityRendererProvider.Context)` |
| standalone `Screen` | `(Component)` либо без аргументов |
| Меню с `@MenuOpeningData` | `(MenuType<?>, int, Inventory, Payload)` и `openingDataCodec()` |
| `BlockCatalog`, `RecipeContent<R>`, `CommandContent`, `ChunkGeneratorContent` | без аргументов |
| `KeyMapping`, `ParticleType`, `MobEffect` | без аргументов |
| `SpriteParticleProvider<T>` | `(SpriteSet)` |

Внедрённые свойства уже содержат ключ регистрации в версиях, где он обязателен.
Изменяйте переданные properties вместо создания нового экземпляра без `setId`.
Поэтому noarg-конструкторы предметов/блоков не используются.
Классы должны быть публичными, конкретными, без незаданных generic-параметров;
вложенные классы — `public static`, с публичными внешними классами.

После завершения соответствующей фазы регистрации:

```java
RegisteredContent.item(TokenItem.class);
RegisteredContent.block(MachineBlock.class);
RegisteredContent.block("mymod:machine");
RegisteredContent.item("mymod:machine");
RegisteredContent.blockEntityType(MachineEntity.class);
RegisteredContent.entityType(Worker.class);
RegisteredContent.menuType(ShopMenu.class);
RegisteredContent.tab("mymod:main");
```

До регистрации lookup выдаёт понятную ошибку жизненного цикла. В конструкторах
контента не обращайтесь к другим ещё не зарегистрированным экземплярам; используйте
отложенные lookup из игровых методов и из `icon()`. Для `BlockEntity` предпочтителен
конструктор с внедрённым типом. В 26.x создание item stacks/чтение их компонентов
также требует завершения нативной фазы привязки компонентов — одного обнаружения
класса или создания `Item` для этого недостаточно.

## Подключение и пример в игре

В этом проекте processor уже подключён. В стороннем моде подключите SDMAL обычным
способом, а JAR `sdmal-ecs-processor` — как `annotationProcessor` в каждом модуле,
компилирующем аннотированные классы. В этом JAR теперь три processor: ECS, пакеты
и контент. Он не нужен в папке `mods`. При объединении JAR сохраняйте и объединяйте
строки `META-INF/sdmal/content` и `META-INF/sdmal/content-client`. Common-объявления
должны присутствовать в общем игровом source set, включая dedicated server;
клиентские объявления не загружаются сервером.

В `example/content` есть полностью зарегистрированный набор:

1. `sdmal:annotated_token` — предмет, `ordinal = -1`;
2. `sdmal:annotated_block` — обычный блок с автоматическим предметом, `ordinal = 0`;
3. `sdmal:annotated_machine` — ECS BlockEntity с отдельным классом блока, `ordinal = 1`;
4. `sdmal:annotated_default_machine` — BlockEntity со стандартным блоком, `ordinal = 2`.

Они находятся во вкладке **SDMAL: Автоматический контент**.
`sdmal:annotated_hidden_item` доступен через `/give`, но не добавляется во вкладки.
Для примеров добавлены модели со стандартными текстурами Minecraft и локализации.

Аннотация регистрирует игровые объекты. Для собственного контента модели,
blockstates, локализации, loot tables, recipes и BlockEntityRenderer добавляются
обычными средствами Minecraft. Существующие native id не перезаписываются:
допускается только объединение разных категорий одного автоматического id,
например Block + BlockEntity + BlockItem.
