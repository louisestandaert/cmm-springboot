import { Client } from "@gradio/client";

const client = await Client.connect("Xue-Jun/RT-Transformer");
const result = await client.predict("/predict", {
    param_0: "CC(=O)NC1=CC=C(C=C1)O", // Put your SMILES string here!
});

console.log(result.data);