import DSKit

extension DSToastMessage {
    /// What a screen says when its save failed: the store undid what was half done, so trying again is safe.
    static var saveFailed: DSToastMessage { DSToastMessage("Não foi possível salvar. Tente de novo.", style: .error) }
}
