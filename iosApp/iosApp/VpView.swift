import SwiftUI
import sharedKit

struct VpView: View {
    @StateObject private var storeOwner = IosViewModelStoreOwner()
    private var viewModel: VpViewModel {
        storeOwner.viewModel()
    }

    @State private var showManageCoursesSheet = false
    @State private var selectedCourseId: String?

    var body: some View {
        NavigationStack {
            Observing(viewModel.vpScreenState) { state in
                VStack(spacing: 0) {
                    if let error = state.error {
                        HStack {
                            Label(error, systemImage: "exclamationmark.triangle")
                            Spacer()
                            Button("Erneut versuchen") {
                                viewModel.refreshAsync()
                            }
                        }
                        .padding()
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .background(Color.red.opacity(0.15))
                    }

                    Group {
                        if state.isLoading && state.schedules.isEmpty {
                            ProgressView()
                                .frame(maxWidth: .infinity, maxHeight: .infinity)
                        } else if state.schedules.isEmpty {
                            VStack(spacing: 12) {
                                Text(MR.strings().vp_no_courses_selected)
                                Button("Klasse hinzufügen") {
                                    showManageCoursesSheet = true
                                }
                                .buttonStyle(.borderedProminent)
                            }
                        } else {
                            pagingView(state: state)
                        }
                    }
                }
                .sheet(isPresented: $showManageCoursesSheet) {
                    SettingsView()
                }
                .toolbar {
                    ToolbarItem(placement: .topBarTrailing) {
                        Button {
                            showManageCoursesSheet = true
                        } label: {
                            Image(systemName: "gearshape")
                        }
                    }
                    /*ToolbarItem(placement: .topBarTrailing) {
                        NavigationLink {
                            VpWebView()
                        } label: {
                            Image(systemName: "safari")
                        }
                    }*/

                    ToolbarItem(placement: .principal) {
                        if state.schedules.count > 1 {
                            Picker("Klasse", selection: $selectedCourseId.animation(.snappy(duration: 0.35))) {
                                ForEach(state.schedules, id: \.course.id) { schedule in
                                    Text(schedule.course.name)
                                        .tag(schedule.course.id)
                                }
                            }
                            .pickerStyle(.segmented)
                        } else {
                            // custom navigation Title for animation TODO not useful anymore
                            ZStack {
                                Text(navigationTitle(state: state))
                                    .font(.headline)
                                    .id(selectedCourseId)
                                    //.transition(.blurReplace)
                            }
                            .animation(.snappy(duration: 0.3), value: selectedCourseId)
                        }
                    }
                }
                .navigationTitle(navigationTitle(state: state))
                .navigationBarTitleDisplayMode(.inline)
                // TODO: replace with onChange(initial: true) when iOS 17 is min version
                .onAppear {
                    ensureValidSelection(in: state.schedules.map(\.course.id))
                }
                .onChange(of: state.schedules.map(\.course.id)) { courseIds in
                    ensureValidSelection(in: courseIds)
                }
            }
        }
    }

    private func ensureValidSelection(in courseIds: [String]) {
        if let selectedCourseId, courseIds.contains(selectedCourseId) {
            return
        }

        selectedCourseId = courseIds.first
    }

    private func navigationTitle(state: VpScreenState) -> String {
        state.schedules.first(where: { $0.course.id == selectedCourseId })?.course.name ?? "Vertretungsplan"
    }
    
    @ViewBuilder
    private func pagingView(state: VpScreenState) -> some View {
        if #available(iOS 17.0, *) {
            ScrollView(.horizontal, showsIndicators: false) {
                LazyHStack(spacing: 0) {
                    ForEach(state.schedules, id: \.course.id) { schedule in
                        courseView(schedule: schedule)
                            .containerRelativeFrame(.horizontal)
                            .id(schedule.course.id)
                    }
                }
                .scrollTargetLayout()
            }
            .scrollTargetBehavior(.paging)
            .scrollPosition(id: $selectedCourseId)
        } else {
            TabView(selection: $selectedCourseId) {
                ForEach(state.schedules, id: \.course.id) { schedule in
                    courseView(schedule: schedule)
                        .tag(schedule.course.id)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
        }
    }
    
    private func courseView(schedule: VpCourseSchedule) -> some View {
        List {
            DaySection(title: "Heute", schedule: schedule.today)
            DaySection(title: "Nächster Schultag", schedule: schedule.tomorrow)
        }
        .refreshable {
            try? await viewModel.refresh()
        }
    }

    // MARK: - Day sections
    struct DaySection: View {
        let title: String
        let schedule: VpDayContent?

        var body: some View {
            if let schedule {
                content(for: schedule)
            } else {
                Section {
                    Label("In Arbeit", systemImage: "hourglass")
                } header: {
                    DayHeader(title: title, schedule: schedule)
                }
            }
        }

        @ViewBuilder
        private func content(for content: VpDayContent) -> some View {
            let header = DayHeader(title: title, schedule: schedule)

            if let info = content.info {
                Section {
                    Text(info)
                } header: {
                    header
                }
                Section {
                    substitutionRows(for: content)
                }
            } else {
                Section {
                    substitutionRows(for: content)
                } header: {
                    header
                }
            }

            if !content.roomChanges.isEmpty {
                Section {
                    SubstitutionList(substitutions: content.roomChanges)
                } header: {
                    Text(MR.strings().vp_room_changes_section_title)
                }
            }
        }

        @ViewBuilder
        private func substitutionRows(for content: VpDayContent) -> some View {
            if content.hasNoEntries {
                Text(MR.strings().vp_no_entries)
            } else if content.substitutions.isEmpty {
                // There are room changes below, so "Keine Einträge" would be misleading.
                Text("Keine Vertretungen")
            } else {
                SubstitutionList(substitutions: content.substitutions)
            }
        }
    }

    struct DayHeader: View {
        let title: String
        let schedule: VpDayContent?

        var body: some View {
            VStack(alignment: .leading) {
                Text(title)
                if let targetDate = schedule?.targetDate {
                    Text(relativeDateFormatter(date: targetDate))
                }
                if let dayString = schedule?.dayString {
                    Text(dayString)
                }
            }
        }
    }
    
    
    // MARK: - Substitution rows
    struct SubstitutionList: View {
        let substitutions: VpEntryGroup

        var body: some View {
            ForEach(substitutions.active, id: \.id) { sub in
                SubstitutionRowView(sub: sub)
            }

            if !substitutions.deleted.isEmpty {
                Label("Gelöscht", systemImage: "trash")
                    .listRowBackground(Color.red.opacity(0.5))
                    .foregroundStyle(.primary)
                    .listRowSeparator(.hidden)

                ForEach(substitutions.deleted, id: \.id) { sub in
                    SubstitutionRowView(sub: sub)
                }
            }
        }
    }

    struct SubstitutionRowView: View {
        let sub: VpSubstitution

        @State private var isExpanded: Bool

        init(sub: VpSubstitution) {
            self.sub = sub
            self.isExpanded = sub.isDeleted
        }

        var body: some View {
            DisclosureGroup(isExpanded: $isExpanded) {
                VStack(alignment: .leading) {
                    Text("zuerst gesehen: \(relativeDateTimeFormatter(time: sub.createdAt))")

                    if sub.isDeleted {
                        // if it's deleted the last change should be the deletion, so this should be fine
                        Text("gelöscht: \(relativeDateTimeFormatter(time: sub.updatedAt))")
                    }
                }
                .foregroundStyle(.secondary)
                .frame(maxWidth: .infinity, alignment: .leading)
            } label: {
                HStack {
                    Text(sub.hour)
                        .frame(width: 20, alignment: .leading)
                    Text(sub.original)
                        .frame(width: 80, alignment: .leading)
                    Image(systemName: "arrow.right")
                        .font(.caption2)
                        .foregroundStyle(.secondary)
                    Text(sub.replacement)
                        .frame(width: 80, alignment: .leading)
                    Text(sub.description_)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
                //.strikethrough(sub.isDeleted)
                //.foregroundStyle(sub.isDeleted ? .secondary : .primary)
            }
            .font(.subheadline)
            .listRowBackground(sub.isDeleted ? Color.red.opacity(0.5) : nil)
        }
    }
}
