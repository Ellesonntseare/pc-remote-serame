using System.Text;
using System.Text.Json;
using System.Security.Cryptography;
using System.Windows.Automation;
using System.Windows.Automation.Text;

// Only the explicit owner action starts this short-lived process. Normal focus
// detection is metadata-only. No clipboard, command line text or activity log.
internal static class FieldEditor
{
    private const int Limit = 16000;
    private sealed class Rejected(string message) : Exception(message);
    private static readonly string Unsupported = "Use the cursor and selection buttons for this field.";
    private static readonly string Changed = "The PC field or text changed. Reopen Edit PC text.";
    private static string Normalize(string text) => text.Replace("\r\n", "\n").Replace('\r', '\n');
    private static string Revision(string id,string scope,string value) =>
        Convert.ToHexString(SHA256.HashData(Encoding.UTF8.GetBytes(id+"\0"+scope+"\0"+value))).ToLowerInvariant();

    private static AutomationElement Target(string id)
    {
        var target=AutomationElement.FocusedElement ?? throw new Rejected(Changed);
        var info=target.Current;
        if(!info.IsEnabled || !info.HasKeyboardFocus || info.IsOffscreen ||
            (info.ControlType!=ControlType.Edit && info.ControlType!=ControlType.Document) ||
            target.GetCurrentPropertyValue(AutomationElement.IsPasswordProperty,true) is not false)
            throw new Rejected(Unsupported);
        if(FieldFocus.Identity(target)!=id)throw new Rejected(Changed);
        return target;
    }

    private static object Process(JsonElement request)
    {
        string id=request.GetProperty("fieldId").GetString()!;
        var element=Target(id);
        var value=element.GetCurrentPatternOrNull(ValuePattern.Pattern) as ValuePattern;
        if(value?.Current.IsReadOnly==true)throw new Rejected(Unsupported);
        bool plain=value!=null && element.Current.ControlType==ControlType.Edit;
        var pattern=plain?null:element.GetCurrentPatternOrNull(TextPattern.Pattern) as TextPattern;
        var selection=pattern?.GetSelection();
        var range=selection?.Length==1 ? selection[0] : null;
        bool selected=range!=null && range.CompareEndpoints(TextPatternRangeEndpoint.Start,range,TextPatternRangeEndpoint.End)!=0;
        string scope=plain?"field":selected?"selection":"line";
        string text,anchor="";
        if(plain)
        {
            text=value!.Current.Value;
        }
        else
        {
            if(range==null || pattern==null || pattern.SupportedTextSelection==SupportedTextSelection.None)
                throw new Rejected(Unsupported);
            if(!selected)range.ExpandToEnclosingUnit(TextUnit.Line);
            if(range.GetAttributeValue(TextPattern.IsReadOnlyAttribute) is not false)throw new Rejected(Unsupported);
            text=range.GetText(Limit+1);
            if(text.Length>Limit)throw new Rejected("Select a shorter section on the PC first.");
            // Leave the paragraph break in the document. Never send Enter to a
            // web form or replace a whole rich document as plain text.
            if(!selected)for(int n=0;n<2 && text.Length>0 && text[^1] is '\n' or '\r';n++)
            {
                if(range.MoveEndpointByUnit(TextPatternRangeEndpoint.End,TextUnit.Character,-1)!=-1)
                    throw new Rejected(Unsupported);
                text=range.GetText(Limit+1);
            }
            if(text.Length==0 || text.Contains('\n') || text.Contains('\r') || text.Contains('\uFFFC'))
                throw new Rejected("Select text within one line on the PC first.");
            var prefix=pattern.DocumentRange;
            prefix.MoveEndpointByRange(TextPatternRangeEndpoint.End,range,TextPatternRangeEndpoint.Start);
            var preceding=prefix.GetText(65537);
            if(preceding.Length>65536)throw new Rejected(Unsupported);
            anchor=preceding;
        }
        if(text.Length>Limit || text.Contains('\0'))throw new Rejected("Select a shorter section on the PC first.");
        string revision=Revision(id,scope,anchor+"\0"+text);
        if(request.GetProperty("action").GetString()=="read")
            return new {ok=true,text=Normalize(text),revision,scope};
        if(request.GetProperty("action").GetString()!="apply" ||
            request.GetProperty("revision").GetString()!=revision)throw new Rejected(Changed);
        string replacement=Normalize(request.GetProperty("text").GetString()!);
        if(replacement.Length>Limit || replacement.Contains('\0'))throw new Rejected(Unsupported);
        if(replacement==Normalize(text))return new {ok=true};
        Target(id);
        if(plain)
        {
            if(value!.Current.Value!=text)throw new Rejected(Changed);
            value.SetValue(text.Contains("\r\n")?replacement.Replace("\n","\r\n"):replacement);
            if(Normalize(value.Current.Value)!=replacement)throw new Rejected("Check the text on the PC before trying again.");
        }
        else
        {
            if(replacement.Contains('\n') || replacement.Contains('\t'))throw new Rejected("Edit one line at a time.");
            if(range!.GetText(Limit+1)!=text)throw new Rejected(Changed);
            range.Select();
            var current=pattern!.GetSelection();
            if(current.Length!=1 || !range.Compare(current[0]) || current[0].GetText(Limit+1)!=text)
                throw new Rejected(Changed);
            Target(id);
            Program.SendEdit(replacement.Length==0?1:0,replacement);
        }
        return new {ok=true};
    }

    private static object? GetCurrentPatternOrNull(this AutomationElement element, AutomationPattern pattern) =>
        element.TryGetCurrentPattern(pattern,out var result)?result:null;

    internal static void Run()
    {
        object result;
        try
        {
            using var request=JsonDocument.Parse(Console.OpenStandardInput());
            result=Process(request.RootElement);
        }
        catch(Rejected error){result=new {ok=false,error=error.Message};}
        catch{result=new {ok=false,error=Unsupported};}
        Console.WriteLine(JsonSerializer.Serialize(result));
    }
}
