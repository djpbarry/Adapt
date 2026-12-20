[![Image.sc forum](https://img.shields.io/badge/dynamic/json.svg?label=forum&url=https%3A%2F%2Fforum.image.sc%2Ftags%2Fadapt.json&query=%24.topic_list.tags.0.topic_count&colorB=brightgreen&suffix=%20topics&logo=data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAA4AAAAOCAYAAAAfSC3RAAABPklEQVR42m3SyyqFURTA8Y2BER0TDyExZ+aSPIKUlPIITFzKeQWXwhBlQrmFgUzMMFLKZeguBu5y+//17dP3nc5vuPdee6299gohUYYaDGOyyACq4JmQVoFujOMR77hNfOAGM+hBOQqB9TjHD36xhAa04RCuuXeKOvwHVWIKL9jCK2bRiV284QgL8MwEjAneeo9VNOEaBhzALGtoRy02cIcWhE34jj5YxgW+E5Z4iTPkMYpPLCNY3hdOYEfNbKYdmNngZ1jyEzw7h7AIb3fRTQ95OAZ6yQpGYHMMtOTgouktYwxuXsHgWLLl+4x++Kx1FJrjLTagA77bTPvYgw1rRqY56e+w7GNYsqX6JfPwi7aR+Y5SA+BXtKIRfkfJAYgj14tpOF6+I46c4/cAM3UhM3JxyKsxiOIhH0IO6SH/A1Kb1WBeUjbkAAAAAElFTkSuQmCC)](https://forum.image.sc/tags/adapt) [![Build](https://github.com/djpbarry/adapt/actions/workflows/maven.yml/badge.svg)](https://github.com/djpbarry/adapt/actions/workflows/maven.yml) ![Commit activity](https://img.shields.io/github/commit-activity/y/djpbarry/adapt?style=plastic) ![GitHub](https://img.shields.io/github/license/djpbarry/adapt?color=green&style=plastic)

# ADAPT

ADAPT (**A**utomated **D**etection and **A**nalysis of **P**ro**T**rusions) is a plug-in developed for the [ImageJ/FIJI](http://fiji.sc/) platform to automatically detect and analyse cell migration and morphodynamics. The program provides whole-cell analysis of multiple cells, while also returning data on individual membrane protrusion events.

## Cite

If you use ADAPT in your research, please cite the following publication:

David J. Barry, Charlotte H. Durkin, Jasmine V. Abella, Michael Way; Open source software for quantification of cell migration, protrusions, and fluorescence intensities. _J Cell Biol_ 2015; 209 (1): 163–180. doi: https://doi.org/10.1083/jcb.201501081

## Get Started

View the below tutorial on YouTube to get started with some [test data](https://github.com/djpbarry/Adapt/tree/master/test_data).

[![YouTube ScreenShot](./docs/_static/YouTube.png)](https://youtu.be/TWD4mrTnXvk?feature=shared)

For more detailed instructions on installation and usage, consult [the documentation](https://adapt-docs.readthedocs.io/).

## Scripting

`Analyse Movie` and `Batch Analysis` are macro-callable and macro-recordable.
Record an interactive run (`Plugins > Macros > Record…`) to capture a replayable
`run(...)` command, or write one directly, e.g.:

    run("Analyse Movie", "params=/path/to/params.json cytosol=2 signal=1 output=/path/to/out");

`params=` points at a `params.json` preset (saved from the GUI via *Save
Preset*), so parameters are tuned interactively and then reused in headless or
batch scripts.
