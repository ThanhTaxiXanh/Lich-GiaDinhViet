import SwiftUI

private enum Palette {
    static let paper = Color(red: 0.96, green: 0.91, blue: 0.81)
    static let card = Color(red: 1.00, green: 0.97, blue: 0.90)
    static let ink = Color(red: 0.09, green: 0.23, blue: 0.29)
    static let red = Color(red: 0.62, green: 0.19, blue: 0.15)
    static let muted = Color(red: 0.43, green: 0.36, blue: 0.28)
}

private enum AppTab: String, CaseIterable, Identifiable {
    case today = "Hôm Nay"
    case month = "Lịch Tháng"
    case events = "Sự Kiện"
    case prayers = "Văn Khấn"
    case settings = "Cài Đặt"
    var id: String { rawValue }
    var symbol: String {
        switch self {
        case .today: return "sun.max"
        case .month: return "calendar"
        case .events: return "calendar.badge.clock"
        case .prayers: return "book.closed"
        case .settings: return "gearshape"
        }
    }
}

struct ContentView: View {
    @State private var selection: AppTab = .today
    var body: some View {
        TabView(selection: $selection) {
            TodayView().tabItem { Label(AppTab.today.rawValue, systemImage: AppTab.today.symbol) }.tag(AppTab.today)
            MonthView().tabItem { Label(AppTab.month.rawValue, systemImage: AppTab.month.symbol) }.tag(AppTab.month)
            EventsView().tabItem { Label(AppTab.events.rawValue, systemImage: AppTab.events.symbol) }.tag(AppTab.events)
            PrayersView().tabItem { Label(AppTab.prayers.rawValue, systemImage: AppTab.prayers.symbol) }.tag(AppTab.prayers)
            SettingsView().tabItem { Label(AppTab.settings.rawValue, systemImage: AppTab.settings.symbol) }.tag(AppTab.settings)
        }.tint(Palette.red)
    }
}

private struct Title: View {
    let text: String
    var body: some View {
        Text(text).font(.system(size: 24, weight: .bold, design: .serif))
            .foregroundStyle(Palette.ink).frame(maxWidth: .infinity, alignment: .leading)
    }
}

private struct TodayView: View {
    private var now: Date { Date() }
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 18) {
                    Title(text: "Hôm Nay")
                    VStack(spacing: 8) {
                        Text(now.formatted(.dateTime.weekday(.wide).day().month(.wide).year().locale(Locale(identifier: "vi_VN"))))
                            .font(.subheadline).foregroundStyle(Palette.muted)
                        Text(String(Calendar.current.component(.day, from: now)))
                            .font(.system(size: 100, weight: .bold, design: .serif)).foregroundStyle(Palette.ink)
                        Text(now.formatted(.dateTime.month(.wide).year().locale(Locale(identifier: "vi_VN"))))
                            .font(.title3.weight(.semibold)).foregroundStyle(Palette.ink)
                        Text("Ngày âm và Can Chi sẽ dùng bộ máy lịch Việt đã được kiểm chứng.")
                            .font(.footnote).multilineTextAlignment(.center).foregroundStyle(Palette.red)
                    }
                    .padding(24).frame(maxWidth: .infinity)
                    .background(Palette.card, in: RoundedRectangle(cornerRadius: 22))
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Tờ lịch của gia đình").font(.headline).foregroundStyle(Palette.ink)
                        Text("Tạo và lưu ảnh lịch theo phong cách giấy cổ điển. iOS không cung cấp API công khai để ứng dụng tự động thay hình nền màn hình khóa.")
                            .font(.footnote).foregroundStyle(Palette.muted)
                    }.padding(18).frame(maxWidth: .infinity, alignment: .leading)
                        .background(Palette.card, in: RoundedRectangle(cornerRadius: 18))
                }.padding()
            }.background(Palette.paper.ignoresSafeArea()).toolbar(.hidden, for: .navigationBar)
        }
    }
}

private struct MonthView: View {
    @State private var month = Date()
    private let columns = Array(repeating: GridItem(.flexible(), spacing: 5), count: 7)
    private let weekdays = ["CN", "T2", "T3", "T4", "T5", "T6", "T7"]
    var body: some View {
        NavigationStack {
            VStack(spacing: 14) {
                Title(text: "Lịch Tháng")
                HStack {
                    Button { shift(-1) } label: { Image(systemName: "chevron.left") }
                    Spacer()
                    Text(month.formatted(.dateTime.month(.wide).year().locale(Locale(identifier: "vi_VN"))))
                        .font(.headline).foregroundStyle(Palette.ink)
                    Spacer()
                    Button { shift(1) } label: { Image(systemName: "chevron.right") }
                }.tint(Palette.red)
                LazyVGrid(columns: columns, spacing: 10) {
                    ForEach(weekdays, id: \.self) { Text($0).font(.caption.bold()).foregroundStyle(Palette.red) }
                    ForEach(1...daysInMonth, id: \.self) { number in
                        Text(String(number)).frame(maxWidth: .infinity, minHeight: 42)
                            .background(Palette.card, in: RoundedRectangle(cornerRadius: 9))
                            .foregroundStyle(Palette.ink)
                    }
                }
                Spacer()
                Text("Ngày âm và ngày lễ sẽ được đồng bộ từ Calendar Core.")
                    .font(.footnote).foregroundStyle(Palette.muted)
            }.padding().background(Palette.paper.ignoresSafeArea()).toolbar(.hidden, for: .navigationBar)
        }
    }
    private var daysInMonth: Int {
        Calendar(identifier: .gregorian).range(of: .day, in: .month, for: month)?.count ?? 30
    }
    private func shift(_ value: Int) {
        month = Calendar(identifier: .gregorian).date(byAdding: .month, value: value, to: month) ?? month
    }
}

private struct EventsView: View {
    @AppStorage("familyEventTitles") private var storedTitles = ""
    @State private var title = ""
    @State private var showComposer = false
    private var titles: [String] { storedTitles.split(separator: "\n").map(String.init) }
    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(titles, id: \.self) { Text($0).foregroundStyle(Palette.ink) }
                } header: { Text("Sổ sự kiện gia đình") }
                Section {
                    Text("Lưu sinh nhật, ngày giỗ và kỷ niệm trên thiết bị.")
                        .font(.footnote).foregroundStyle(Palette.muted)
                }
            }.scrollContentBackground(.hidden).background(Palette.paper)
                .navigationTitle("Sự Kiện")
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        Button { showComposer = true } label: { Image(systemName: "plus") }
                    }
                }
                .alert("Thêm sự kiện", isPresented: $showComposer) {
                    TextField("Tên sự kiện", text: $title)
                    Button("Hủy", role: .cancel) { title = "" }
                    Button("Lưu") {
                        let trimmed = title.trimmingCharacters(in: .whitespacesAndNewlines)
                        if !trimmed.isEmpty { storedTitles = (storedTitles.isEmpty ? "" : storedTitles + "\n") + trimmed }
                        title = ""
                    }
                }
        }
    }
}

private struct PrayersView: View {
    private let categories = ["Văn khấn gia tiên", "Mùng Một và ngày Rằm", "Lễ, Tết truyền thống", "Cưới hỏi và việc hiếu", "Lễ tại đền, chùa"]
    var body: some View {
        NavigationStack {
            List(categories, id: \.self) { item in
                VStack(alignment: .leading, spacing: 4) {
                    Text(item).foregroundStyle(Palette.ink)
                    Text("Nội dung đang được chuẩn hóa theo nguồn và dị bản.")
                        .font(.caption).foregroundStyle(Palette.muted)
                }.listRowBackground(Palette.card)
            }.scrollContentBackground(.hidden).background(Palette.paper).navigationTitle("Văn Khấn")
        }
    }
}

private struct SettingsView: View {
    private let rows = [
        ("Ảnh lịch màn hình khóa", "Tạo ảnh và lưu để đặt thủ công trên iOS."),
        ("Tiện ích", "Các công cụ lịch nằm trong Cài Đặt, không tạo tab riêng."),
        ("Widget", "Cấu hình widget và hướng dẫn thêm ra màn hình chính."),
        ("Thông báo", "Cấu hình nhắc sự kiện và ngày kỷ niệm."),
        ("Sao lưu & quyền riêng tư", "Quản lý dữ liệu gia đình trên thiết bị.")
    ]
    var body: some View {
        NavigationStack {
            List(rows, id: \.0) { row in
                VStack(alignment: .leading, spacing: 4) {
                    Text(row.0).font(.headline).foregroundStyle(Palette.ink)
                    Text(row.1).font(.caption).foregroundStyle(Palette.muted)
                }.padding(.vertical, 4).listRowBackground(Palette.card)
            }.scrollContentBackground(.hidden).background(Palette.paper).navigationTitle("Cài Đặt")
        }
    }
}
