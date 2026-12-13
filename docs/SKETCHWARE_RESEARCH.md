# Sketchware Pro design-workflow research

Sketchware Pro is organized around a visual-first app-building flow: users create a project, compose Views on a canvas, configure selected View properties, define event logic with blocks, and build an APK. Its documentation describes View, Event, and Components as separate project areas. In its first-project guide, the View area contains a widget palette, a design canvas, and properties for the selected component. Event handlers are opened separately and edited as Scratch-like blocks.[1] [2]

A View design is serialized as Android layout XML, while event-block logic is translated into Java. The component guide names `main.xml` and `MainActivity.java` as the default outputs. It explains that the visual editor produces the XML and that event blocks produce Java code.[3] The documented example adds an Intent component and connects a button click event to navigation, illustrating how UI widgets, events, and app components work together.[4]

The current Sketchware Pro repository README maps `Jx` to Activity Java generation, `Ox` to layout XML generation, `Lx` to component/listener source generation, and `ProjectBuilder` to project compilation.[5] The inspected generator implementations consume persisted project data and view/block models. `Ox` creates a root layout, walks view records, emits widget tags and attributes, and handles layout-specific properties. `Jx` collects imports, fields, component initializers, and generated event code. `ProjectBuilder` coordinates resource compilation, source handling, DEX generation, libraries, and APK packaging.[6] These are useful architectural references, not code to transplant.

The Sketchware Pro repository labels itself source-available rather than open source. Its license notice warns against reusing its code in other serious projects and says the authors do not own the upstream Sketchware code.[7] RAAZ IDE should therefore implement its own designer, project format, generators, and visual assets. This research uses public documentation and source structure only; it does not copy Sketchware source files or artwork.

## RAAZ IDE implementation priorities

The RAAZ workspace already has a saved canvas and a Java-generation action. The next design-first steps are to make Design the initial workspace tab, render recognizable widget previews and icons, persist editable properties and hierarchy, and make the generated Android layout match the canvas. The following step is to connect widget events to a small validated block model and generate code for those supported actions. Project export/import should use a versioned ZIP containing the project model, source, resources, and metadata, with validation before import. Each stage should have unit tests and an APK build check. Sketchware Pro's own documentation describes event-driven blocks as the main path for behavior, rather than making manual Java editing the primary workflow.[1] [3]

## References

[1]: https://github.com/danbulant/sketchware-docs/blob/master/docs/en/first-project.md "Sketchware documentation: creating a first project"
[2]: https://docs.sketchware.pro/docs/course/basics/view "Sketchware Pro documentation: View editor"
[3]: https://docs.sketchware.pro/docs/course/basics/event "Sketchware Pro documentation: Events"
[4]: https://docs.sketchware.pro/docs/course/basics/component "Sketchware Pro documentation: Components and activities"
[5]: https://github.com/Sketchware-Pro/Sketchware-Pro/blob/main/README.md "Sketchware Pro source repository README"
[6]: https://github.com/Sketchware-Pro/Sketchware-Pro/tree/main/app/src/main/java/a/a/a "Sketchware Pro generator and project-builder source directory"
[7]: https://github.com/Sketchware-Pro/Sketchware-Pro/blob/main/LICENSE.md "Sketchware Pro source-availability and reuse notice"
[8]: https://sketchware.pro/ "Sketchware Pro official product site"
[9]: https://docs.sketchware.pro/docs/category/blocks "Sketchware Pro block documentation index"
