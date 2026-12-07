#import <UIKit/UIKit.h>
#import <React/RCTViewManager.h>
#import <React/RCTView.h>
#import <React/RCTConvert.h>

#import "MixpanelSwiftSessionReplay.h"

@interface MixpanelSessionReplayViewManager : RCTViewManager
@end

@implementation MixpanelSessionReplayViewManager

RCT_EXPORT_MODULE(MixpanelSessionReplayView)

- (UIView *)view
{
  return [[RCTView alloc] init];
}

// `nil` means the prop was removed: clear the flag so automatic masking applies again,
// rather than keeping the last value. Android handles a removed prop the same way.
RCT_CUSTOM_VIEW_PROPERTY(sensitive, BOOL, RCTView)
{
  if (json == nil) {
    [MixpanelSwiftSessionReplay clearMPReplaySensitiveWithView:view];
    return;
  }

  [MixpanelSwiftSessionReplay setMPReplaySensitiveWithValue:[RCTConvert BOOL:json] view:view];
}

// Declares the text recorded for this view in the wireframe. Orthogonal to `sensitive`:
// declared text is authored by the developer, so it ships even for a masked view. `nil`
// clears the declaration, which is what a removed or emptied prop sends.
RCT_CUSTOM_VIEW_PROPERTY(wireframeText, NSString *, RCTView)
{
  NSString *text = [json isKindOfClass:[NSString class]] ? (NSString *)json : nil;
  [MixpanelSwiftSessionReplay setMPWireframeTextWithValue:text view:view];
}

@end
