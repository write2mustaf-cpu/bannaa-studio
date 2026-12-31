package ai.m3ecanvas.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.LibraryBooks
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BreakfastDining
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CallToAction
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatColorText
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Height
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.HorizontalRule
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LinearScale
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MotionPhotosOn
import androidx.compose.material.icons.filled.Museum
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RamenDining
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.ToggleOn
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Redo
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewCarousel
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WebAsset
import androidx.compose.material.icons.filled.WidthNormal
import androidx.compose.material.icons.filled.Yard
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.SmartButton
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.VerticalSplit
import androidx.compose.material.icons.filled.ViewSidebar
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.RunCircle
import androidx.compose.material.icons.filled.Bolt

/** The icon names the documents carry, mapped to the Material icons that draw them. */
object M3Icons {

    private val map: Map<String, ImageVector> by lazy {
        mapOf(
            "add" to Icons.Filled.Add,
            "add_box" to Icons.Filled.AddBox,
            "add_circle" to Icons.Filled.AddCircle,
            "android" to Icons.Filled.Android,
            "arrow_back" to Icons.Filled.ArrowBack,
            "arrow_drop_down" to Icons.Filled.ArrowDropDown,
            "arrow_forward" to Icons.Filled.ArrowForward,
            "attach_file" to Icons.Filled.AttachFile,
            "auto_awesome" to Icons.Filled.AutoAwesome,
            "auto_stories" to Icons.Filled.AutoStories,
            "bookmark" to Icons.Filled.Bookmark,
            "breakfast_dining" to Icons.Filled.BreakfastDining,
            "brush" to Icons.Filled.Brush,
            "buttons_alt" to Icons.Filled.SmartButton,
            "calendar_month" to Icons.Filled.CalendarMonth,
            "call_to_action" to Icons.Filled.CallToAction,
            "chat_bubble" to Icons.Filled.ChatBubble,
            "check" to Icons.Filled.Check,
            "check_box" to Icons.Filled.CheckBox,
            "check_box_outline_blank" to Icons.Filled.CheckBoxOutlineBlank,
            "check_circle" to Icons.Filled.CheckCircle,
            "chevron_right" to Icons.Filled.ChevronRight,
            "close" to Icons.Filled.Close,
            "logout" to Icons.AutoMirrored.Filled.Logout,
            "cloud_off" to Icons.Filled.CloudOff,
            "code" to Icons.Filled.Code,
            "content_copy" to Icons.Filled.ContentCopy,
            "dark_mode" to Icons.Filled.DarkMode,
            "dashboard" to Icons.Filled.Dashboard,
            "delete" to Icons.Filled.Delete,
            "directions_bus" to Icons.Filled.DirectionsBus,
            "directions_walk" to Icons.Filled.DirectionsWalk,
            "download" to Icons.Filled.Download,
            "drag_handle" to Icons.Filled.DragHandle,
            "eco" to Icons.Filled.Eco,
            "edit" to Icons.Filled.Edit,
            "edit_note" to Icons.Filled.EditNote,
            "event" to Icons.Filled.Event,
            "expand_less" to Icons.Filled.ExpandLess,
            "expand_more" to Icons.Filled.ExpandMore,
            "favorite" to Icons.Filled.Favorite,
            "fitness_center" to Icons.Filled.FitnessCenter,
            "flight_takeoff" to Icons.Filled.FlightTakeoff,
            "format_bold" to Icons.Filled.FormatBold,
            "format_color_text" to Icons.Filled.FormatColorText,
            "format_italic" to Icons.Filled.FormatItalic,
            "format_size" to Icons.Filled.FormatSize,
            "format_underlined" to Icons.Filled.FormatUnderlined,
            "hand" to Icons.Filled.Handyman,
            "height" to Icons.Filled.Height,
            "home" to Icons.Filled.Home,
            "horizontal_rule" to Icons.Filled.HorizontalRule,
            "image" to Icons.Filled.Image,
            "info" to Icons.Filled.Info,
            "insights" to Icons.Filled.Insights,
            "install_mobile" to Icons.Filled.InstallMobile,
            "landscape" to Icons.Filled.Landscape,
            "language" to Icons.Filled.Language,
            "layers" to Icons.Filled.Layers,
            "light_mode" to Icons.Filled.LightMode,
            "linear_scale" to Icons.Filled.LinearScale,
            "local_florist" to Icons.Filled.LocalFlorist,
            "map" to Icons.Filled.Map,
            "library_books" to Icons.Filled.LibraryBooks,
            "widgets" to Icons.Filled.Widgets,
            "cloud" to Icons.Filled.Cloud,
            "storage" to Icons.Filled.Storage,
            "analytics" to Icons.Filled.Analytics,
            "campaign" to Icons.Filled.Campaign,
            "hub" to Icons.Filled.Hub,
            "bar_chart" to Icons.Filled.BarChart,
            "menu" to Icons.Filled.Menu,
            "menu_book" to Icons.Filled.MenuBook,
            "mic" to Icons.Filled.Mic,
            "more_vert" to Icons.Filled.MoreVert,
            "motion_blur" to Icons.Filled.MotionPhotosOn,
            "museum" to Icons.Filled.Museum,
            "notifications" to Icons.Filled.Notifications,
            "open_in_full" to Icons.Filled.OpenInFull,
            "package_2" to Icons.Filled.Archive,
            "palette" to Icons.Filled.Palette,
            "pause" to Icons.Filled.Pause,
            "person" to Icons.Filled.Person,
            "photo_camera" to Icons.Filled.PhotoCamera,
            "play_arrow" to Icons.Filled.PlayArrow,
            "progress_activity" to Icons.Filled.Sync,
            "radio_button_checked" to Icons.Filled.RadioButtonChecked,
            "ramen_dining" to Icons.Filled.RamenDining,
            "receipt_long" to Icons.Filled.ReceiptLong,
            "refresh" to Icons.Filled.Refresh,
            "restaurant" to Icons.Filled.Restaurant,
            "run" to Icons.Filled.RunCircle,
            "savings" to Icons.Filled.Savings,
            "schedule" to Icons.Filled.Schedule,
            "schedule_send" to Icons.Filled.Send,
            "science" to Icons.Filled.Science,
            "search" to Icons.Filled.Search,
            "send" to Icons.Filled.Send,
            "settings" to Icons.Filled.Settings,
            "share" to Icons.Filled.Share,
            "shopping_basket" to Icons.Filled.ShoppingBasket,
            "sliders" to Icons.Filled.Tune,
            "smart_toy" to Icons.Filled.SmartToy,
            "spa" to Icons.Filled.Spa,
            "splitscreen_right" to Icons.Filled.Splitscreen,
            "sports_gymnastics" to Icons.Filled.FitnessCenter,
            "sports_martial_arts" to Icons.Filled.RunCircle,
            "star" to Icons.Filled.Star,
            "bolt" to Icons.Filled.Bolt,
            "star_border" to Icons.Filled.StarBorder,
            "tab" to Icons.Filled.Tab,
            "task_alt" to Icons.Filled.TaskAlt,
            "text_fields" to Icons.Filled.TextFields,
            "title" to Icons.Filled.Title,
            "toggle_on" to Icons.Filled.ToggleOn,
            "toolbar" to Icons.Filled.WebAsset,
            "train" to Icons.Filled.Train,
            "translate" to Icons.Filled.Translate,
            "tune" to Icons.Filled.Tune,
            "undo" to Icons.Filled.Undo,
            "arrow_upward" to Icons.Filled.ArrowUpward,
            "arrow_downward" to Icons.Filled.ArrowDownward,
            "folder_open" to Icons.Filled.FolderOpen,
            "link" to Icons.Filled.Link,
            "redo" to Icons.Filled.Redo,
            "upload" to Icons.Filled.Upload,
            "view_carousel" to Icons.Filled.ViewCarousel,
            "water_drop" to Icons.Filled.WaterDrop,
            "web_asset" to Icons.Filled.WebAsset,
            "bottom_sheets" to Icons.Filled.VerticalSplit,
            "bottom_navigation" to Icons.Filled.Menu,
            "side_navigation" to Icons.Filled.ViewSidebar,
            "label" to Icons.Filled.Label,
            "width" to Icons.Filled.WidthNormal,
            "yard" to Icons.Filled.Yard,
            "zoom_in" to Icons.Filled.ZoomIn,
            "zoom_out" to Icons.Filled.ZoomOut,
            "save" to Icons.Filled.Save,
            "folder" to Icons.Filled.Folder,
            "description" to Icons.Filled.Description,
            "data_object" to Icons.Filled.DataObject,
            "article" to Icons.Filled.Article,
            "key" to Icons.Filled.Key,
            "add_comment" to Icons.Filled.AddComment,
            "terminal" to Icons.Filled.Terminal,
        )
    }

    fun of(name: String?): ImageVector = map[name] ?: Icons.Filled.Circle
}
