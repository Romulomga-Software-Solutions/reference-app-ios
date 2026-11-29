import DSKit
import SwiftUI

/// An item's row: the title, and the note under it when there is one. The list and the picker show items the same way.
struct ItemRow: View {
    let title: String
    let note: String

    var body: some View {
        VStack(alignment: .leading, spacing: DSSpacing.xxs) {
            Text(title)
                .font(DSTypography.body().weight(.semibold))

            if !note.isEmpty {
                Text(note)
                    .font(DSTypography.footnote())
            }
        }
    }
}
